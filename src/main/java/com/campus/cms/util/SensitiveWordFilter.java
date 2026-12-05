package com.campus.cms.util;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.entity.CmsSensitiveWord;
import com.campus.cms.mapper.CmsSensitiveWordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 敏感词过滤器（甲·M2 评论互动管理）
 *
 * <p><b>为什么用 Trie 树而不是逐词 {@code String.contains()}</b>：
 * 设敏感词 m 个、文本长度 n。
 * <ul>
 *   <li>逐词匹配：m 次全文扫描，复杂度 O(m × n)。1000 个词 × 200 字 = 20 万次字符比较</li>
 *   <li>Trie 树：从每个起点沿树走，走不动就换下一个起点，
 *       复杂度 O(n × L)，L 为最长词长度（通常 3–5），<b>与词库大小无关</b></li>
 * </ul>
 *
 * <p>词库分两级，各建一棵树：
 * <ul>
 *   <li><b>级别 1（替换）</b>：命中后替换成 {@code ***}，评论照常发布</li>
 *   <li><b>级别 2（拦截）</b>：命中直接拒绝提交，连发布机会都不给</li>
 * </ul>
 * 分开建树是因为两级的处理逻辑不同，混在一棵树里还要额外记级别，反而更慢。
 */
@Component
public class SensitiveWordFilter implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(SensitiveWordFilter.class);

    /** 级别 1：替换为星号 */
    public static final int LEVEL_MASK = 1;
    /** 级别 2：直接拦截 */
    public static final int LEVEL_BLOCK = 2;

    private static final char MASK = '*';

    @Autowired
    private CmsSensitiveWordMapper sensitiveWordMapper;

    private volatile TrieNode maskRoot = new TrieNode();
    private volatile TrieNode blockRoot = new TrieNode();

    /**
     * Bean 初始化完成后加载词库。
     *
     * <p>用 {@link InitializingBean} 而不是 {@code @PostConstruct}：
     * JDK 11 起移除了 {@code javax.annotation} 模块，
     * 用它需要额外引入 annotation-api 依赖，本工程刻意保持依赖精简。
     */
    @Override
    public void afterPropertiesSet() {
        refresh();
    }

    /**
     * 重建两棵 Trie 树。管理端增删敏感词后调用。
     */
    public synchronized void refresh() {
        List<CmsSensitiveWord> words = sensitiveWordMapper.selectList(
                new LambdaQueryWrapper<CmsSensitiveWord>().eq(CmsSensitiveWord::getStatus, 1));

        TrieNode newMaskRoot = new TrieNode();
        TrieNode newBlockRoot = new TrieNode();
        int maskCount = 0;
        int blockCount = 0;

        for (CmsSensitiveWord word : words) {
            if (word.getWord() == null || word.getWord().trim().isEmpty()) {
                continue;
            }
            String text = word.getWord().trim();
            if (word.getLevel() != null && word.getLevel() == LEVEL_BLOCK) {
                insert(newBlockRoot, text);
                blockCount++;
            } else {
                insert(newMaskRoot, text);
                maskCount++;
            }
        }

        this.maskRoot = newMaskRoot;
        this.blockRoot = newBlockRoot;
        log.info("敏感词库已加载：替换级 {} 条，拦截级 {} 条", maskCount, blockCount);
    }

    private void insert(TrieNode root, String word) {
        TrieNode node = root;
        for (char c : word.toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
        }
        node.end = true;
    }

    /**
     * 把文本中的替换级敏感词逐字替换成 {@code *}，长度保持不变。
     */
    public String filter(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        char[] chars = text.toCharArray();
        int i = 0;
        while (i < chars.length) {
            int matchedLength = matchAt(maskRoot, chars, i);
            if (matchedLength > 0) {
                for (int k = i; k < i + matchedLength; k++) {
                    chars[k] = MASK;
                }
                i += matchedLength;
            } else {
                i++;
            }
        }
        return new String(chars);
    }

    /**
     * 是否含有拦截级敏感词（命中则不允许提交）。
     */
    public boolean containsBlocked(String text) {
        return firstMatch(blockRoot, text) != null;
    }

    /**
     * 是否含有任意敏感词（仅用于提示，不区分级别）。
     */
    public boolean containsAny(String text) {
        return firstMatch(maskRoot, text) != null || firstMatch(blockRoot, text) != null;
    }

    /** 返回命中的第一个拦截级敏感词，未命中返回 null（用于给用户明确提示） */
    public String firstBlockedWord(String text) {
        return firstMatch(blockRoot, text);
    }

    private String firstMatch(TrieNode root, String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            int len = matchAt(root, chars, i);
            if (len > 0) {
                return new String(chars, i, len);
            }
        }
        return null;
    }

    /**
     * 从 start 位置起尝试匹配，返回命中长度；未命中返回 0。
     *
     * <p>取<b>最长匹配</b>（贪婪）：否则词库里同时有「代考」和「代考机构」时，
     * 短词会先命中，长词的剩余部分变成明文漏网。
     */
    private int matchAt(TrieNode root, char[] chars, int start) {
        TrieNode node = root;
        int lastEnd = -1;
        for (int i = start; i < chars.length; i++) {
            node = node.children.get(chars[i]);
            if (node == null) {
                break;
            }
            if (node.end) {
                lastEnd = i;
            }
        }
        return lastEnd < 0 ? 0 : lastEnd - start + 1;
    }

    /** Trie 节点 */
    private static class TrieNode {
        private final Map<Character, TrieNode> children = new HashMap<>();
        private boolean end;
    }
}
