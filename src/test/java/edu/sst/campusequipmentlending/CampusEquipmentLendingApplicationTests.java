package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.exception.GlobalExceptionHandler;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CampusEquipmentLendingApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentItemRepository itemRepository;

    @Autowired
    private LendingDeskProfileRepository profileRepository;

    @BeforeEach
    void cleanDatabase() {
        itemRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughAndCrudFlow() throws Exception {
        // 1. Create Media Lab Lending Desk
        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Media Lab Lending Desk",
                                  "email": "media-desk@example.test",
                                  "equipmentSummary": "Camera and audio equipment",
                                  "supportedCategories": ["media", "audio"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("media", "audio")))
                .andReturn();

        JsonNode profileJson = objectMapper.readTree(profileResult.getResponse().getContentAsString());
        long profileId = profileJson.get("id").asLong();

        // 2. Create Camera CAM-014 under that profile
        MvcResult itemResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Camera CAM-014",
                                  "description": "Mirrorless camera kit with battery and bag",
                                  "categories": ["camera"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.description").value("Mirrorless camera kit with battery and bag"))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("camera")))
                .andExpect(jsonPath("$.ownerId").value(profileId))
                .andReturn();

        JsonNode itemJson = objectMapper.readTree(itemResult.getResponse().getContentAsString());
        long itemId = itemJson.get("id").asLong();

        // 3. Paginated list and retrieve by ID
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/listings/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));

        // 4. Mixed-case tag search (complete tag match only)
        mockMvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(profileId))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/profiles/search").param("tag", "med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(itemId))
                .andExpect(jsonPath("$.totalElements").value(1));

        // 5. Retrieve listing through its owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void putReplacesFullStateAndPatchEdgeCases() throws Exception {
        long profileId = createProfile("Engineering Desk", "eng-desk@example.test", "Toolkits and soldering gear", "[\"toolkits\"]");
        long itemId = createListing("Soldering Kit", "Basic soldering kit for lab use", "[\"toolkits\"]", profileId);

        // PUT replaces full editable state on profile
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Engineering Makerspace Desk",
                                  "email": "makerspace@example.test",
                                  "equipmentSummary": "Soldering and electronics gear",
                                  "supportedCategories": ["electronics", "toolkits"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.deskName").value("Engineering Makerspace Desk"))
                .andExpect(jsonPath("$.email").value("makerspace@example.test"))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("electronics", "toolkits")));

        // Empty PATCH body is a valid no-op
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Engineering Makerspace Desk"))
                .andExpect(jsonPath("$.email").value("makerspace@example.test"))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("electronics", "toolkits")));

        // Explicit null in PATCH is rejected with 400 and leaves stored data unchanged
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Should Not Save",
                                  "email": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles/" + profileId))
                .andExpect(jsonPath("$.errors").isMap());

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Engineering Makerspace Desk"))
                .andExpect(jsonPath("$.email").value("makerspace@example.test"));

        // PATCH updates only supplied field
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "deskName": "Updated Makerspace Desk" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Updated Makerspace Desk"))
                .andExpect(jsonPath("$.email").value("makerspace@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Soldering and electronics gear"));

        // PATCH [] clears category tags on profile
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "supportedCategories": [] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supportedCategories", hasSize(0)));

        // PUT replaces full editable state on listing
        mockMvc.perform(put("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Soldering Station PRO-2",
                                  "description": "Temperature controlled station",
                                  "categories": ["electronics"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Soldering Station PRO-2"))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("electronics")));

        // Empty PATCH body on listing is a valid no-op
        mockMvc.perform(patch("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Soldering Station PRO-2"));

        // Explicit null on assetName in listing PATCH is rejected with 400 and preserves data
        mockMvc.perform(patch("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": null,
                                  "description": "Should not update"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/listings/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Soldering Station PRO-2"))
                .andExpect(jsonPath("$.description").value("Temperature controlled station"));

        // PATCH [] clears categories on listing
        mockMvc.perform(patch("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "categories": [] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", hasSize(0)));
    }

    @Test
    void validationRulesOnCreateReplaceAndPatch() throws Exception {
        long profileId = createProfile("Audio Desk", "audio@example.test", "Microphones and recorders", "[\"audio\"]");
        long itemId = createListing("Mic M-1", "Condenser microphone kit", "[\"audio\"]", profileId);

        // Invalid profile POST returns 400 with field errors
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "A",
                                  "email": "not-an-email",
                                  "equipmentSummary": "Hi",
                                  "supportedCategories": ["", "12345678901234567890123456789012345678901"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.deskName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.equipmentSummary").exists());

        // Creating profile with empty tags [] is valid (0 to 10 tags allowed)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "General Desk",
                                  "email": "general@example.test",
                                  "equipmentSummary": "General campus equipment",
                                  "supportedCategories": []
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.supportedCategories", hasSize(0)));

        // More than 10 tags rejected with 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Too Many Tags",
                                  "email": "toomany@example.test",
                                  "equipmentSummary": "Equipment with too many tags",
                                  "supportedCategories": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.supportedCategories").exists());

        // Missing tags array (null) rejected with 400
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Tripod T-1",
                                  "description": "Heavy duty aluminum tripod",
                                  "categories": null,
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categories").exists());

        // Email > 254 chars rejected with 400
        String longEmail = "a".repeat(245) + "@example.test";
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Long Email Desk",
                                  "email": "%s",
                                  "equipmentSummary": "Testing max email length",
                                  "supportedCategories": []
                                }
                                """.formatted(longEmail)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        // Invalid PUT on profile leaves data unchanged
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": " ",
                                  "email": "audio@example.test",
                                  "equipmentSummary": "Microphones and recorders",
                                  "supportedCategories": ["audio"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").exists());

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Audio Desk"));

        // Invalid listing POST (non-positive ownerId, short description)
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "X",
                                  "description": "No",
                                  "categories": [],
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.assetName").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        // Invalid PATCH with blank string leaves stored data unchanged
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "deskName": "   " }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "assetName": "" }
                                """))
                .andExpect(status().isBadRequest());

        // Verify trimmed-length check: "   a   " has trimmed length 1 < 2
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "deskName": "   a   " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.deskName").exists());

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Audio Desk"));

        // Verify valid padded strings whose TRIMMED lengths satisfy max rules are accepted
        String paddedName = "  " + "N".repeat(100) + "  ";
        String paddedTag = "  " + "t".repeat(40) + "  ";
        String paddedEmail = "  padded@example.test  ";
        String paddedSummary = "  " + "S".repeat(1000) + "  ";
        long countBefore = profileRepository.count();

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "%s",
                                  "email": "%s",
                                  "equipmentSummary": "%s",
                                  "supportedCategories": ["%s"]
                                }
                                """.formatted(paddedName, paddedEmail, paddedSummary, paddedTag)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deskName").value("N".repeat(100)))
                .andExpect(jsonPath("$.email").value("padded@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("S".repeat(1000)))
                .andExpect(jsonPath("$.supportedCategories[0]").value("t".repeat(40)));

        // Padded search tag whose trimmed length is 40 succeeds
        mockMvc.perform(get("/api/profiles/search").param("tag", paddedTag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(1));

        // Padded search tag whose trimmed length is 41 is rejected with 400
        mockMvc.perform(get("/api/profiles/search").param("tag", "  " + "t".repeat(41) + "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        // Invalid POST leaves total profile count unchanged
        long countAfterValid = profileRepository.count();
        assertThat(countAfterValid).isEqualTo(countBefore + 1);
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "   x   ",
                                  "email": "bad-email",
                                  "equipmentSummary": "no",
                                  "supportedCategories": ["ok"]
                                }
                                """))
                .andExpect(status().isBadRequest());
        assertThat(profileRepository.count()).isEqualTo(countAfterValid);
    }

    @Test
    void paginationOnAllFiveRoutesIncludingEmptyAndOutOfRange() throws Exception {
        // Empty database: all collection routes return 200 with totalPages=0, first=true, last=true
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // Empty database with page=5: totalPages=0, first=true AND last=true
        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings").param("page", "5").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/search").param("tag", "media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/search").param("tag", "camera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // Seed 5 profiles (all with "media" tag; first has duplicate case-variant to verify DISTINCT)
        long p1 = createProfile("Desk 1", "d1@example.test", "Equipment desk 1", "[\"media\", \"Media\"]");
        long p2 = createProfile("Desk 2", "d2@example.test", "Equipment desk 2", "[\"media\"]");
        long p3 = createProfile("Desk 3", "d3@example.test", "Equipment desk 3", "[\"media\"]");
        long p4 = createProfile("Desk 4", "d4@example.test", "Equipment desk 4", "[\"media\"]");
        long p5 = createProfile("Desk 5", "d5@example.test", "Equipment desk 5", "[\"media\"]");

        // Page 0, size 2 -> [p1, p2], first=true, last=false, totalElements=5, totalPages=3
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.content[1].id").value(p2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Page 1, size 2 -> [p3, p4], first=false, last=false
        mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(p3))
                .andExpect(jsonPath("$.content[1].id").value(p4))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(false));

        // Page 2, size 2 -> [p5], first=false, last=true
        mockMvc.perform(get("/api/profiles").param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(p5))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // Out-of-range page -> 200, empty content, accurate totals
        mockMvc.perform(get("/api/profiles").param("page", "10").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(10))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // DISTINCT tag search pagination count across 5 profiles
        mockMvc.perform(get("/api/profiles/search").param("tag", "MEDIA").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Seed 3 listings owned by p1 (item 1 has case-variant tags)
        long i1 = createListing("Camera 1", "Camera equipment kit 1", "[\"camera\", \"CAMERA\"]", p1);
        long i2 = createListing("Camera 2", "Camera equipment kit 2", "[\"camera\"]", p1);
        long i3 = createListing("Camera 3", "Camera equipment kit 3", "[\"camera\"]", p1);

        // GET /api/listings paginated
        mockMvc.perform(get("/api/listings").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(i1))
                .andExpect(jsonPath("$.content[1].id").value(i2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        // GET /api/listings/search paginated with DISTINCT count
        mockMvc.perform(get("/api/listings/search").param("tag", "camera").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(i3))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // GET /api/listings/by-owner/{ownerId} paginated
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        // Existing owner with no listings -> 200 empty page
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void errorHandlingForIdsPagingMalformedRequestsNotFoundDuplicateAndFrameworkStatuses() throws Exception {
        long profileId = createProfile("Audio Desk", "audio@example.test", "Microphones and cables", "[\"audio\"]");
        long profile2 = createProfile("Tool Desk", "tools@example.test", "Tools and electronics", "[\"tools\"]");

        // Invalid IDs (0, -1, non-numeric) -> 400
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());
        mockMvc.perform(get("/api/profiles/-5"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        mockMvc.perform(get("/api/listings/0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/abc"))
                .andExpect(status().isBadRequest());

        // Invalid paging params -> 400
        mockMvc.perform(get("/api/profiles").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());
        mockMvc.perform(get("/api/profiles").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());
        mockMvc.perform(get("/api/profiles").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());
        mockMvc.perform(get("/api/listings").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());
        mockMvc.perform(get("/api/listings").param("size", "xyz"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());

        // Missing or blank or oversized search tag -> 400
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
        mockMvc.perform(get("/api/listings/search").param("tag", "a".repeat(41)))
                .andExpect(status().isBadRequest());

        // Malformed JSON -> 400 with empty errors map
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isEmpty());

        // Duplicate email on POST, PUT, PATCH -> 409 with empty errors map
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Duplicate Desk",
                                  "email": "AUDIO@example.test",
                                  "equipmentSummary": "Other gear description",
                                  "supportedCategories": ["audio"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(put("/api/profiles/{id}", profile2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Tool Desk",
                                  "email": "AUDIO@example.test",
                                  "equipmentSummary": "Tools and electronics",
                                  "supportedCategories": ["tools"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", profile2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "audio@example.test" }
                                """))
                .andExpect(status().isConflict());

        // Updating profile with its own email succeeds (200)
        mockMvc.perform(patch("/api/profiles/{id}", profile2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "TOOLS@example.test" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("TOOLS@example.test"));

        // 404 Not Found with ErrorResponse format
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/profiles/99999"))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Mic M-1",
                                  "description": "Condenser microphone kit",
                                  "categories": ["audio"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Framework HTTP statuses preserved: 405 and 415
        mockMvc.perform(delete("/api/profiles/{id}", profileId))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void catchAllReturnsSafe500WithoutLeakingInternalDetails() throws Exception {
        MockMvc standalone = MockMvcBuilders
                .standaloneSetup(new FailingTestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        standalone.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/test/boom"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(jsonPath("$.message", not(containsString("secret-db-password"))));
    }

    @Test
    void recordsSurviveApplicationRestart(@TempDir Path tempDir) {
        String dbUrl = "jdbc:h2:file:" + tempDir.resolve("restart-test").toAbsolutePath().toString().replace("\\", "/")
                + ";DB_CLOSE_ON_EXIT=FALSE";
        String[] args = {
                "--server.port=0",
                "--spring.datasource.url=" + dbUrl,
                "--spring.datasource.driver-class-name=org.h2.Driver",
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--spring.jpa.hibernate.ddl-auto=update",
                "--spring.h2.console.enabled=false"
        };

        Long savedProfileId;
        Long savedItemId;

        try (ConfigurableApplicationContext firstRun = SpringApplication.run(CampusEquipmentLendingApplication.class, args)) {
            var profileService = firstRun.getBean(LendingDeskProfileService.class);
            var itemService = firstRun.getBean(EquipmentItemService.class);

            var profile = profileService.create(new LendingDeskProfileCreateRequest(
                    "Media Lab Lending Desk",
                    "media-desk@example.test",
                    "Camera and audio equipment",
                    List.of("media")
            ));
            savedProfileId = profile.id();

            var item = itemService.create(new EquipmentItemCreateRequest(
                    "Camera CAM-014",
                    "Mirrorless camera kit with battery and bag",
                    List.of("camera"),
                    savedProfileId
            ));
            savedItemId = item.id();
        }

        // Restart against the exact same file-based H2 database
        try (ConfigurableApplicationContext secondRun = SpringApplication.run(CampusEquipmentLendingApplication.class, args)) {
            var profileService = secondRun.getBean(LendingDeskProfileService.class);
            var itemService = secondRun.getBean(EquipmentItemService.class);

            var reloadedProfile = profileService.findById(savedProfileId);
            assertThat(reloadedProfile.deskName()).isEqualTo("Media Lab Lending Desk");
            assertThat(reloadedProfile.email()).isEqualTo("media-desk@example.test");
            assertThat(reloadedProfile.supportedCategories()).containsExactly("media");

            var reloadedItems = itemService.findByOwnerId(savedProfileId, 0, 10);
            assertThat(reloadedItems.totalElements()).isEqualTo(1);
            assertThat(reloadedItems.content().get(0).id()).isEqualTo(savedItemId);
            assertThat(reloadedItems.content().get(0).assetName()).isEqualTo("Camera CAM-014");
        }
    }

    private long createProfile(String deskName, String email, String summary, String categoriesJson) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "%s",
                                  "email": "%s",
                                  "equipmentSummary": "%s",
                                  "supportedCategories": %s
                                }
                                """.formatted(deskName, email, summary, categoriesJson)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createListing(String assetName, String description, String categoriesJson, long ownerId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "%s",
                                  "description": "%s",
                                  "categories": %s,
                                  "ownerId": %d
                                }
                                """.formatted(assetName, description, categoriesJson, ownerId)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @RestController
    static class FailingTestController {
        @GetMapping("/test/boom")
        public String boom() {
            throw new IllegalStateException("Unexpected failure with secret-db-password");
        }
    }
}
