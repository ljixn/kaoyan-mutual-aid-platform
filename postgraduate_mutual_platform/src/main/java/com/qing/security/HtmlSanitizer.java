package com.qing.security;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.owasp.encoder.Encode;
import org.springframework.stereotype.Component;

@Component
public class HtmlSanitizer {

    private final Safelist safelist = Safelist.relaxed()
            .addAttributes("a", "target", "rel")
            .addProtocols("a", "href", "http", "https")
            .addProtocols("img", "src", "http", "https")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer nofollow");

    public String richText(String html) {
        return html == null ? null : Jsoup.clean(html, "", safelist,
                new org.jsoup.nodes.Document.OutputSettings().prettyPrint(false));
    }

    public String plainText(String text) {
        return text == null ? null : Encode.forHtml(text);
    }
}
