package com.qing.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HtmlSanitizerTest {

    private final HtmlSanitizer sanitizer = new HtmlSanitizer();

    @Test
    void removesScriptsEventHandlersAndUnsafeUrls() {
        String result = sanitizer.richText("<p onclick=\"alert(1)\">安全</p><script>alert(1)</script>"
                + "<a href=\"javascript:alert(1)\">链接</a><img src=\"x\" onerror=\"alert(1)\">");

        assertThat(result).contains("<p>安全</p>", "链接");
        assertThat(result).doesNotContain("script", "onclick", "onerror", "javascript:", "src=");
    }

    @Test
    void keepsAllowedRichTextAndHttpImages() {
        String result = sanitizer.richText("<p>正文 <strong>重点</strong></p><img src=\"https://example.com/a.png\">");

        assertThat(result).contains("<p>正文 <strong>重点</strong></p>", "https://example.com/a.png");
    }

    @Test
    void escapesPlainText() {
        assertThat(sanitizer.plainText("<script>alert('x')</script>"))
                .doesNotContain("<script>").contains("&lt;script&gt;");
    }
}
