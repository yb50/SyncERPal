package com.yb.SyncERPal;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:record_id_tests",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CreateRecordIdTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authorization;

    @BeforeAll
    void logInAsAdmin() throws Exception {
        ObjectNode credentials = objectMapper.createObjectNode()
                .put("username", "record-id-admin")
                .put("password", UUID.randomUUID().toString());
        mockMvc.perform(post("/users/setup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials.deepCopy().put("role", "ADMIN").toString()))
                .andExpect(status().isOk());

        String loginResponse = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials.toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        authorization = "Bearer " + objectMapper.readTree(loginResponse).required("token").asString();
    }

    @Test
    void suppliedItemIdDoesNotOverwriteAnExistingItem() throws Exception {
        long originalId = recordId(create("/items", item("ORIGINAL", "Original item", 2)));
        JsonNode original = read("/items/" + originalId);

        JsonNode created = create("/items", item("NEW", "New item", 4)
                .put("id", originalId)
                .put("quantity", 99));
        long newId = recordId(created);

        assertNotEquals(originalId, newId);
        assertEquals(original, read("/items/" + originalId));
        JsonNode saved = read("/items/" + newId);
        assertEquals("NEW", saved.required("sku").asString());
        assertEquals("New item", saved.required("name").asString());
        assertEquals(4, saved.required("lowStockThreshold").asInt());
        assertEquals(0, saved.required("quantity").asInt());
    }

    @Test
    void suppliedLocationIdDoesNotOverwriteAnExistingLocation() throws Exception {
        long originalId = recordId(create("/locations", location("OLD", "Original location")));
        JsonNode original = findRecord(read("/locations"), originalId);

        JsonNode created = create("/locations", location("NEW", "New location").put("id", originalId));
        long newId = recordId(created);

        assertNotEquals(originalId, newId);
        JsonNode locations = read("/locations");
        assertEquals(original, findRecord(locations, originalId));
        JsonNode saved = findRecord(locations, newId);
        assertEquals("NEW", saved.required("code").asString());
        assertEquals("New location", saved.required("name").asString());
    }

    @Test
    void suppliedMovementIdCreatesOneHistoryEntryAndAppliesStockOnce() throws Exception {
        long itemId = recordId(create("/items", item("MOVEMENT", "Movement item", 0)));
        long locationId = recordId(create("/locations", location("MOVEMENT", "Movement location")));
        long originalId = recordId(create("/stock-movements", movement(itemId, locationId, 5, "Initial receipt")));
        String historyPath = "/items/" + itemId + "/stock-movements";
        JsonNode originalHistory = read(historyPath);
        JsonNode original = findRecord(originalHistory, originalId);

        JsonNode created = create("/stock-movements", movement(itemId, locationId, 3, "Second receipt")
                .put("id", originalId));
        long newId = recordId(created);

        assertNotEquals(originalId, newId);
        JsonNode history = read(historyPath);
        assertEquals(originalHistory.size() + 1, history.size());
        assertEquals(original, findRecord(history, originalId));
        JsonNode saved = findRecord(history, newId);
        assertEquals(3, saved.required("quantity").asInt());
        assertEquals("Second receipt", saved.required("note").asString());
        assertEquals(8, read("/items/" + itemId).required("quantity").asInt());

        JsonNode balances = read("/inventory-balances");
        for (JsonNode balance : balances) {
            if (balance.required("itemId").asLong() == itemId
                    && balance.required("locationId").asLong() == locationId) {
                assertEquals(8, balance.required("quantity").asInt());
                return;
            }
        }
        throw new AssertionError("Expected a balance for the movement's item and location.");
    }

    private ObjectNode item(String sku, String name, int threshold) {
        return objectMapper.createObjectNode().put("sku", sku).put("name", name)
                .put("lowStockThreshold", threshold);
    }

    private ObjectNode location(String code, String name) {
        return objectMapper.createObjectNode().put("code", code).put("name", name);
    }

    private ObjectNode movement(long itemId, long locationId, int quantity, String note) {
        return objectMapper.createObjectNode().put("itemId", itemId).put("locationId", locationId)
                .put("type", "IN").put("quantity", quantity).put("note", note);
    }

    private JsonNode create(String path, ObjectNode request) throws Exception {
        String response = mockMvc.perform(post(path)
                        .header(HttpHeaders.AUTHORIZATION, authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private JsonNode read(String path) throws Exception {
        String response = mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private long recordId(JsonNode record) {
        long id = record.required("id").asLong();
        assertTrue(id > 0, "Expected a server-generated record ID");
        return id;
    }

    private JsonNode findRecord(JsonNode records, long id) {
        for (JsonNode record : records) {
            if (record.required("id").asLong() == id) {
                return record;
            }
        }
        throw new AssertionError("Expected to find record " + id);
    }
}
