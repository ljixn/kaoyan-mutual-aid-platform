package com.qing.utils;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class PictureResolver {
    private PictureResolver() {}

    private static final String COVER_BASE = "/postgraduate/front/img/covers/";
    private static final String MATH_COVER = COVER_BASE + "math.svg";
    private static final String ENGLISH_COVER = COVER_BASE + "english.svg";
    private static final String POLITICS_COVER = COVER_BASE + "politics.svg";
    private static final String CS_COVER = COVER_BASE + "cs.svg";
    private static final String EDUCATION_COVER = COVER_BASE + "education.svg";
    private static final String LITERATURE_COVER = COVER_BASE + "literature.svg";
    private static final String PSYCHOLOGY_COVER = COVER_BASE + "psychology.svg";
    private static final String MANAGEMENT_COVER = COVER_BASE + "management.svg";
    private static final String[] GENERAL_COVERS = {
            COVER_BASE + "general-a.svg", COVER_BASE + "general-b.svg", COVER_BASE + "general-c.svg"
    };

    private static final String[] FORCE_REPLACE_HOSTS = {
            "picsum.photos", "doubanio.com", "tup.tsinghua.edu.cn",
            "upload.wikimedia.org", "c.pxhere.com"
    };

    public static String resolveCommodityPicture(String name, String picture) {
        String text = safeJoin(name, null);
        String expected = chooseByKeywords(text);
        return pickPicture(picture, expected);
    }

    public static String resolveMaterialPicture(String title, String categoryName, String picture) {
        String text = safeJoin(title, categoryName);
        String expected = chooseByKeywords(text);
        return pickPicture(picture, expected);
    }

    private static String pickPicture(String picture, String expected) {
        String normalized = normalizePicture(picture);
        if (StringUtils.isBlank(normalized)) {
            return expected;
        }
        if (normalized.startsWith(COVER_BASE) || normalized.startsWith("/postgraduate/front/img/")) {
            return normalized;
        }
        if (normalized.startsWith("img/")) {
            return "/postgraduate/front/" + normalized;
        }
        if (isPlaceholderHost(normalized)) {
            return expected;
        }
        if (isCuratedImage(normalized)) {
            return expected;
        }
        return normalized;
    }

    private static boolean isPlaceholderHost(String picture) {
        if (StringUtils.isBlank(picture)) {
            return false;
        }
        for (String host : FORCE_REPLACE_HOSTS) {
            if (picture.contains(host)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCuratedImage(String picture) {
        return picture.contains("/img/covers/")
                || picture.endsWith("generic-book-cover.png")
                || picture.endsWith("li-yongle-linear-algebra.png");
    }

    private static String normalizePicture(String picture) {
        if (picture == null) {
            return null;
        }
        return picture.split(",")[0];
    }

    private static String safeJoin(String left, String right) {
        List<String> parts = new ArrayList<>();
        if (StringUtils.isNotBlank(left)) {
            parts.add(left);
        }
        if (StringUtils.isNotBlank(right)) {
            parts.add(right);
        }
        return String.join(" ", parts);
    }

    private static String chooseByKeywords(String text) {
        if (containsAny(text, "数学", "高数", "线代", "线性代数", "概率", "微积分", "公式")) {
            return MATH_COVER;
        }
        if (containsAny(text, "英语", "英文", "作文", "词汇", "阅读")) {
            return ENGLISH_COVER;
        }
        if (containsAny(text, "政治", "时政", "毛中特", "思修")) {
            return POLITICS_COVER;
        }
        if (containsAny(text, "计算机", "数据结构", "操作系统", "网络", "组成原理", "编程", "软件")) {
            return CS_COVER;
        }
        if (containsAny(text, "教育", "教学")) {
            return EDUCATION_COVER;
        }
        if (containsAny(text, "文学", "汉语", "语文")) {
            return LITERATURE_COVER;
        }
        if (containsAny(text, "心理")) {
            return PSYCHOLOGY_COVER;
        }
        if (containsAny(text, "管理")) {
            return MANAGEMENT_COVER;
        }
        return GENERAL_COVERS[Math.floorMod(text.hashCode(), GENERAL_COVERS.length)];
    }

    private static boolean containsAny(String text, String... keywords) {
        if (StringUtils.isBlank(text)) {
            return false;
        }
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
