package lms.api.system;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import lms.api.config.SecurityConfiguration;
import lms.api.system.client.FileGateway;
import lms.api.system.web.FileController;
import lms.api.web.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Chỉ link nội dung là công khai; mọi API file khác cần token. */
@WebMvcTest(FileController.class)
@Import({SecurityConfiguration.class, ApiExceptionHandler.class})
class FileControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean FileGateway files;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void linkNoiDungKhongCanTokenConUploadVaDanhSachThiCan() throws Exception {
        UUID tenant = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        when(files.content(tenant, id + ".png"))
                .thenReturn(ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(new byte[] {1, 2}));

        mvc.perform(get("/api/files/content/tenants/" + tenant + "/" + id + ".png"))
                .andExpect(status().isOk()).andExpect(content().bytes(new byte[] {1, 2}));
        mvc.perform(get("/api/files")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/files").file(new MockMultipartFile("file", "a.png", "image/png", new byte[] {1})))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tenFileSaiDangBiChanTaiLmsApi() throws Exception {
        mvc.perform(get("/api/files/content/tenants/" + UUID.randomUUID() + "/..%2F..%2Fsecret.png"))
                .andExpect(status().is4xxClientError());
        mvc.perform(get("/api/files/content/tenants/" + UUID.randomUUID() + "/abc.png"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));
        verifyNoInteractions(files);
    }

    @Test
    void uploadThieuFileTra400MaKhongGoiSystem() throws Exception {
        mvc.perform(multipart("/api/files").with(jwt()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FILE_EMPTY"));
        verifyNoInteractions(files);
    }

    @Test
    void uploadChuyenTiepKhiCoToken() throws Exception {
        when(files.upload(any())).thenReturn(ResponseEntity.status(201).contentType(MediaType.APPLICATION_JSON)
                .body("{\"id\":\"x\"}".getBytes()));

        mvc.perform(multipart("/api/files").file(new MockMultipartFile("file", "a.png", "image/png", new byte[] {1}))
                        .with(jwt()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value("x"));
    }
}
