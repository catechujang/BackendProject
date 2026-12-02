package com.pairing.admin;

import com.pairing.support.ApiTestSupport;
import com.pairing.user.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminUserApiTest extends ApiTestSupport {

    @Test
    void 회원_목록은_최근_가입순이고_검색과_상태_필터가_된다() throws Exception {
        User admin = createAdmin("admin");
        createUser("alice", "앨리스");
        User bob = createUser("bob", "밥");
        bob.ban();
        userRepository.saveAndFlush(bob);

        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].loginId").value("bob"));

        mockMvc.perform(get("/api/admin/users").param("keyword", "앨리").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].loginId").value("alice"));

        mockMvc.perform(get("/api/admin/users").param("status", "BANNED").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].status").value("BANNED"));
    }

    @Test
    void 정지하면_기존_토큰도_바로_막히고_해제하면_다시_쓸_수_있다() throws Exception {
        User admin = createAdmin("admin");
        User user = createUser("user", "회원");
        String userToken = bearer(user);

        mockMvc.perform(patch("/api/admin/users/{id}/status", user.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "BANNED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("BANNED"));

        mockMvc.perform(get("/api/users/me").header("Authorization", userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("U004"));

        mockMvc.perform(patch("/api/admin/users/{id}/status", user.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "ACTIVE"))))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(get("/api/users/me").header("Authorization", userToken))
                .andExpect(status().isOk());
    }

    @Test
    void 권한을_ADMIN_으로_바꾸면_관리자_API를_쓸_수_있다() throws Exception {
        User admin = createAdmin("admin");
        User user = createUser("user", "회원");

        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(user)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/users/{id}/role", user.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"));

        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(user)))
                .andExpect(status().isOk());
    }

    @Test
    void 본인_권한_상태는_바꿀_수_없고_잘못된_값은_400() throws Exception {
        User admin = createAdmin("admin");

        mockMvc.perform(patch("/api/admin/users/{id}/role", admin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("role", "USER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("M001"));

        mockMvc.perform(patch("/api/admin/users/{id}/status", admin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "KING"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/admin/users/{id}/status", 99999).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "BANNED"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("U005"));
    }
}
