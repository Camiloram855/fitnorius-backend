package com.camilo.fitnorius.storage;

import com.camilo.fitnorius.model.Banner;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"image.storage=r2", "R2_ACCOUNT_ID=00000000000000000000000000000000",
        "R2_BUCKET=test", "R2_ACCESS_KEY_ID=test", "R2_SECRET_ACCESS_KEY=test",
        "R2_PUBLIC_URL=", "RAILWAY_PUBLIC_DOMAIN=api.example.org"})
@AutoConfigureMockMvc
class R2IntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockitoSpyBean R2Images images;

    @Test
    void privateBucketUsesBackendUrlsAndOnlyServesImagePaths() throws Exception {
        String key = "fitnorius/banner/a1zrp6eurmuqgdtiqdnk.jpg";
        var banner = new Banner("https://res.cloudinary.com/test/image/upload/v42/" + key);
        assertEquals("https://api.example.org/api/media/" + key, mapper.valueToTree(banner).get("imageUrl").asText());
        byte[] data = {1, 2, 3};
        doReturn(data).when(images).read(key);
        mvc.perform(get("/api/media/" + key)).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg")).andExpect(content().bytes(data));
        mvc.perform(get("/api/media/fitnorius/products/secret.txt")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void uploadedBannerAndPopupAreReturnedOnSubsequentReads() throws Exception {
        var file = new MockMultipartFile("file", "new.png", "image/png",
                new byte[]{(byte) 0x89, 80, 78, 71, 13, 10, 26, 10});
        for (String folder : new String[]{"banner", "promotion-popup"}) {
            String prefix = "fitnorius/" + folder + "/";
            String key = prefix + "new.png";
            String url = "https://api.example.org/api/media/" + key;
            var stored = new ImageStorage.Stored("/api/media/" + key, "r2:" + key, "png", null, null, 8, null);
            doReturn(stored).when(images).upload(any(), eq(prefix));
            boolean banner = folder.equals("banner");
            String endpoint = "/api/" + folder;
            mvc.perform(multipart(endpoint + (banner ? "/upload" : "/save")).file(file).param("active", "true"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").value(url));
            mvc.perform(get(endpoint + (banner ? "/all" : "")))
                    .andExpect(status().isOk()).andExpect(jsonPath(banner ? "$[0].imageUrl" : "$.imageUrl").value(url));
        }
    }
}
