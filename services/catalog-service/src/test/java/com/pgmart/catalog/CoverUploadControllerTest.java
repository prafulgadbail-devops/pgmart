package com.pgmart.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class CoverUploadControllerTest {

    private final CoverUploads uploads = mock(CoverUploads.class);
    private final Auth auth = mock(Auth.class);
    private final CoverUploadController controller = new CoverUploadController(uploads, auth);

    @Test
    void anAdminGetsAnUploadAddress() {
        CoverUploads.Upload upload = new CoverUploads.Upload("https://s3/put", "https://img/c.png", "image/png");
        when(auth.admin("Bearer admin")).thenReturn(new AuthUser(1, "a@example.com", "Admin", "ADMIN"));
        when(uploads.create("image/png", 1000)).thenReturn(upload);

        assertThat(controller.create("Bearer admin", new CoverUploadController.CoverRequest("image/png", 1000))).isEqualTo(upload);
    }

    @Test
    void aShopperIsRefused() {
        when(auth.admin("Bearer shopper")).thenThrow(ApiException.forbidden());

        assertThatThrownBy(() -> controller.create("Bearer shopper", new CoverUploadController.CoverRequest("image/png", 1000)))
                .isInstanceOf(ApiException.class);
    }
}
