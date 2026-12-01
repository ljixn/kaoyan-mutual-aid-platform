package com.qing.config;

import com.qing.security.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UploadPolicyTest {

    private final UploadPolicy policy = new UploadPolicy();

    @Test
    void acceptsPngWithMatchingSignatureAndRandomizesName() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a, 1});

        UploadPolicy.StoredFile stored = policy.validate(file);

        assertThat(stored.getFileName()).matches("[0-9a-f]{32}\\.png").isNotEqualTo("avatar.png");
        assertThat(stored.getContentType()).isEqualTo("image/png");
    }

    @Test
    void rejectsSpoofedPngAndHtmlUpload() {
        MockMultipartFile spoofed = new MockMultipartFile("file", "fake.png", "image/png", "<script>".getBytes());
        MockMultipartFile html = new MockMultipartFile("file", "payload.html", "text/html", "<html>".getBytes());

        assertThatThrownBy(() -> policy.validate(spoofed)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> policy.validate(html)).isInstanceOf(ApiException.class);
    }

    @Test
    void rejectsEmptyAndOversizedFiles() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        MockMultipartFile oversized = new MockMultipartFile("file", "a.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThatThrownBy(() -> policy.validate(empty)).isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus().value()).isEqualTo(400);
        assertThatThrownBy(() -> policy.validate(oversized)).isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus().value()).isEqualTo(413);
    }
}
