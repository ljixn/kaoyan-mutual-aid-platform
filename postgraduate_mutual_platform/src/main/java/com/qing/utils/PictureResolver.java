package com.qing.utils;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;

public final class PictureResolver {
    private PictureResolver() {}

    private static final String MATH_IMAGE =
            "https://c.pxhere.com/photos/22/34/math_blackboard_education_classroom_chalkboard_chalk_learning_formula-562631.jpg!d";
    private static final String BOOKS_IMAGE =
            "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Stack_of_Books.jpg/1280px-Stack_of_Books.jpg";
    private static final String TEXTBOOK_IMAGE =
            "https://upload.wikimedia.org/wikipedia/commons/thumb/6/63/Textbook.JPG/1280px-Textbook.JPG";
    private static final String POLITICS_IMAGE =
            "https://upload.wikimedia.org/wikipedia/commons/thumb/1/18/Flag_of_the_People%27s_Republic_of_China.jpg/1280px-Flag_of_the_People%27s_Republic_of_China.jpg";

    private static final String[] FORCE_REPLACE_HOSTS = {
            "picsum.photos",
            "doubanio.com",
            "tup.tsinghua.edu.cn"
    };

    private static final String[] MATH_KEYWORDS = {
            "\\u6570\\u5b66", "\\u9ad8\\u6570", "\\u7ebf\\u4ee3", "\\u7ebf\\u6027\\u4ee3\\u6570",
            "\\u6982\\u7387", "\\u771f\\u9898", "\\u516c\\u5f0f"
    };
    private static final String[] ENGLISH_KEYWORDS = {
            "\\u82f1\\u8bed", "\\u4f5c\\u6587", "\\u8bcd\\u6c47", "\\u9605\\u8bfb"
    };
    private static final String[] POLITICS_KEYWORDS = {
            "\\u653f\\u6cbb", "\\u65f6\\u653f", "\\u80cc\\u8bf5", "\\u51b2\\u523a"
    };
    private static final String[] PROFESSIONAL_KEYWORDS = {
            "\\u4e13\\u4e1a", "\\u8ba1\\u7b97\\u673a", "\\u7ecf\\u6d4e", "\\u7ecf\\u6d4e\\u5b66"
    };
    private static final String[] REVIEW_KEYWORDS = {
            "\\u590d\\u8bd5", "\\u590d\\u4e60", "\\u7ecf\\u9a8c", "\\u7b56\\u7565"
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
        return picture.equals(MATH_IMAGE)
                || picture.equals(BOOKS_IMAGE)
                || picture.equals(TEXTBOOK_IMAGE)
                || picture.equals(POLITICS_IMAGE);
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
        if (containsAny(text, MATH_KEYWORDS)) {
            return MATH_IMAGE;
        }
        if (containsAny(text, ENGLISH_KEYWORDS)) {
            return BOOKS_IMAGE;
        }
        if (containsAny(text, POLITICS_KEYWORDS)) {
            return POLITICS_IMAGE;
        }
        if (containsAny(text, PROFESSIONAL_KEYWORDS)) {
            return TEXTBOOK_IMAGE;
        }
        if (containsAny(text, REVIEW_KEYWORDS)) {
            return BOOKS_IMAGE;
        }
        return BOOKS_IMAGE;
    }

    private static boolean containsAny(String text, String[] keywords) {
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
