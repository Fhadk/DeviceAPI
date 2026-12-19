package com.example.deviceapi.controller;

import com.example.deviceapi.repository.DeviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeviceControllerIntegrationTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    DeviceRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void createAndFetchDevice() throws Exception {
        String response = mvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"iPhone 16\",\"brand\":\"Apple\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("available"))
                .andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(response, "$.id");
        mvc.perform(get("/api/v1/devices/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("iPhone 16"));
    }

    @Test
    void rejectsBlankName() throws Exception {
        mvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"brand\":\"Apple\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listsByBrandCaseInsensitively() throws Exception {
        create("iPhone", "Apple", "available");
        mvc.perform(get("/api/v1/devices/by-brand").param("brand", "apple"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].brand").value("Apple"));
    }

    @Test
    void rejectsWhitespaceOnlyPatchAndEmptyPatch() throws Exception {
        String id = create("Pixel", "Google", "available");
        mvc.perform(patch("/api/v1/devices/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/devices/" + id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enforcesInUseRulesAndAllowsStateOnlyPatch() throws Exception {
        String id = create("Pixel", "Google", "in-use");
        mvc.perform(patch("/api/v1/devices/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pixel Pro\"}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/devices/" + id)).andExpect(status().isConflict());
        mvc.perform(patch("/api/v1/devices/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"state\":\"available\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("available"));
    }

    @Test
    void creationTimestampCannotBeChangedThroughPatch() throws Exception {
        String response = mvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Immutable time\",\"brand\":\"Acme\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(response, "$.id");
        String createdAt = com.jayway.jsonpath.JsonPath.read(response, "$.createdAt");
        mvc.perform(patch("/api/v1/devices/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"createdAt\":\"2000-01-01T00:00:00Z\",\"name\":\"Immutable time updated\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.createdAt").value(createdAt));
    }

    @Test
    void rejectsInvalidUuidAndMissingFilterParameter() throws Exception {
        mvc.perform(get("/api/v1/devices/not-a-uuid")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/devices/by-brand")).andExpect(status().isBadRequest());
    }

    @Test
    void persistedDeviceCanBeReadAfterSeparateRequest() throws Exception {
        String id = create("Persistent device", "Acme", "available");
        mvc.perform(get("/api/v1/devices/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Persistent device"));
    }

    private String create(String name, String brand, String state) throws Exception {
        String response = mvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"brand\":\"" + brand + "\",\"state\":\"" + state + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(response, "$.id");
    }
}
