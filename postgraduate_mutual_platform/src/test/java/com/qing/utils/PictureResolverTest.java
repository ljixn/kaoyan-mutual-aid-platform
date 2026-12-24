package com.qing.utils;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PictureResolverTest {

    @Test
    void mapsDifferentSubjectsToDistinctLocalCovers() {
        String math = PictureResolver.resolveMaterialPicture("演示线性代数整理", "数学资料", null);
        String english = PictureResolver.resolveMaterialPicture("演示英语复习提纲", "公共课资料", null);
        String cs = PictureResolver.resolveMaterialPicture("演示计算机网络整理", "计算机资料", null);
        String literature = PictureResolver.resolveMaterialPicture("演示文学理论提纲", "综合备考", null);
        String education = PictureResolver.resolveMaterialPicture("演示教育学基础提纲", "综合备考", null);

        assertThat(math).endsWith("/covers/math.svg");
        assertThat(english).endsWith("/covers/english.svg");
        assertThat(cs).endsWith("/covers/cs.svg");
        assertThat(literature).endsWith("/covers/literature.svg");
        assertThat(education).endsWith("/covers/education.svg");
        assertThat(java.util.Arrays.asList(math, english, cs, literature, education)).doesNotHaveDuplicates();
    }

    @Test
    void replacesLegacyExternalCoversAndNormalizesRelativePaths() {
        String legacy = PictureResolver.resolveMaterialPicture("演示数学复习提纲", "数学资料",
                "https://upload.wikimedia.org/wikipedia/commons/old.jpg");
        String relative = PictureResolver.resolveCommodityPicture("演示数学复习全书",
                "img/commodity/books/kaoyan-math-review.png");

        assertThat(legacy).endsWith("/covers/math.svg");
        assertThat(relative).isEqualTo("/postgraduate/front/img/commodity/books/kaoyan-math-review.png");
    }

    @Test
    void deterministicFallbackIsLocalAndStable() {
        String first = PictureResolver.resolveMaterialPicture("专业课备考秘籍", "其他", null);
        String again = PictureResolver.resolveMaterialPicture("专业课备考秘籍", "其他", null);
        assertThat(first).isEqualTo(again).startsWith("/postgraduate/front/img/covers/").endsWith(".svg");
    }
}
