package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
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

        // 3. List and retrieve by ID
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Media Lab Lending Desk"));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"));

        // 4. Mixed-case tag search (complete tag match only)
        mockMvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profileId));

        mockMvc.perform(get("/api/profiles/search").param("tag", "med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(itemId));

        // 5. Retrieve listing through its owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].assetName").value("Camera CAM-014"));
    }

    @Test
    void putReplacesFullStateAndPatchPreservesOmittedOrNullFields() throws Exception {
        long profileId = createProfile("Engineering Desk", "eng-desk@example.test", "Toolkits", "[\"toolkits\"]");
        long itemId = createListing("Soldering Kit", "Basic soldering kit", "[\"toolkits\"]", profileId);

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

        // PATCH updates only supplied fields; explicit null preserves existing values
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Updated Makerspace Desk",
                                  "email": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName").value("Updated Makerspace Desk"))
                .andExpect(jsonPath("$.email").value("makerspace@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Soldering and electronics gear"));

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

        // PATCH updates only description; explicit null on assetName preserves existing
        mockMvc.perform(patch("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": null,
                                  "description": "Temperature controlled station with stand"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName").value("Soldering Station PRO-2"))
                .andExpect(jsonPath("$.description").value("Temperature controlled station with stand"))
                .andExpect(jsonPath("$.ownerId").value(profileId));
    }

    @Test
    void errorStatusesForInvalidInputMissingRecordAndDuplicateEmail() throws Exception {
        long profileId = createProfile("Audio Desk", "audio@example.test", "Microphones", "[\"audio\"]");

        // 409 Conflict for duplicate email (case-insensitive)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Duplicate Desk",
                                  "email": "AUDIO@example.test",
                                  "equipmentSummary": "Other gear",
                                  "supportedCategories": ["audio"]
                                }
                                """))
                .andExpect(status().isConflict());

        // 400 Bad Request for invalid input
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "",
                                  "email": "not-an-email",
                                  "equipmentSummary": "Summary",
                                  "supportedCategories": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        // 404 Not Found for missing profile
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());

        // 404 Not Found for missing owner when creating listing
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Mic M-1",
                                  "description": "Condenser mic",
                                  "categories": ["audio"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // 404 Not Found for unknown owner in by-owner lookup
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());

        // 200 OK with empty array for existing owner with no listings
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 400 Bad Request for invalid listing input
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "",
                                  "description": "",
                                  "categories": [],
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        // 404 Not Found for PUT/PATCH on missing profile and listing
        mockMvc.perform(put("/api/profiles/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Missing",
                                  "email": "missing@example.test",
                                  "equipmentSummary": "None",
                                  "supportedCategories": ["misc"]
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/profiles/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "deskName": "Missing" }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/listings/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Missing",
                                  "description": "Missing",
                                  "categories": ["misc"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/listings/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "assetName": "Missing" }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void edgeCasesDistinctTagsDuplicateEmailOnUpdateAndEmptyResults() throws Exception {
        // Empty list returns []
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Create two profiles (first has case-variant tags to verify DISTINCT)
        long profile1 = createProfile("Media Lab", "media1@example.test", "Cameras", "[\"media\", \"Media\"]");
        long profile2 = createProfile("Tool Lab", "tools@example.test", "Tools", "[\"tools\"]");

        // DISTINCT tag search returns profile1 only once
        mockMvc.perform(get("/api/profiles/search").param("tag", "MEDIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(profile1));

        // Create listing with case-variant tags
        long item1 = createListing("Camera CAM-014", "Mirrorless kit", "[\"camera\", \"CAMERA\"]", profile1);

        // DISTINCT listing search returns item1 only once; partial match returns []
        mockMvc.perform(get("/api/listings/search").param("tag", "camera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(item1));

        mockMvc.perform(get("/api/listings/search").param("tag", "cam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Blank / missing search tag returns 400
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest());

        // Duplicate email on PUT and PATCH returns 409
        mockMvc.perform(put("/api/profiles/{id}", profile2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Tool Lab",
                                  "email": "MEDIA1@example.test",
                                  "equipmentSummary": "Tools",
                                  "supportedCategories": ["tools"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", profile2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "media1@example.test" }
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

        // PATCH with blank string or empty categories list returns 400
        mockMvc.perform(patch("/api/profiles/{id}", profile1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "deskName": "   " }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", profile1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "supportedCategories": [] }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", item1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "assetName": "" }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", item1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "categories": [] }
                                """))
                .andExpect(status().isBadRequest());

        // PATCH / PUT listing with unknown ownerId returns 404
        mockMvc.perform(patch("/api/listings/{id}", item1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "ownerId": 99999 }
                                """))
                .andExpect(status().isNotFound());

        // Reassign listing to another existing owner succeeds (200)
        mockMvc.perform(patch("/api/listings/{id}", item1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "ownerId": %d }
                                """.formatted(profile2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(profile2));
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
            var profileService = firstRun.getBean(edu.sst.campusequipmentlending.service.LendingDeskProfileService.class);
            var itemService = firstRun.getBean(edu.sst.campusequipmentlending.service.EquipmentItemService.class);

            var profile = profileService.create(new edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest(
                    "Media Lab Lending Desk",
                    "media-desk@example.test",
                    "Camera and audio equipment",
                    List.of("media")
            ));
            savedProfileId = profile.id();

            var item = itemService.create(new edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest(
                    "Camera CAM-014",
                    "Mirrorless camera kit with battery and bag",
                    List.of("camera"),
                    savedProfileId
            ));
            savedItemId = item.id();
        }

        // Restart against the exact same file-based H2 database
        try (ConfigurableApplicationContext secondRun = SpringApplication.run(CampusEquipmentLendingApplication.class, args)) {
            var profileService = secondRun.getBean(edu.sst.campusequipmentlending.service.LendingDeskProfileService.class);
            var itemService = secondRun.getBean(edu.sst.campusequipmentlending.service.EquipmentItemService.class);

            var reloadedProfile = profileService.findById(savedProfileId);
            assertThat(reloadedProfile.deskName()).isEqualTo("Media Lab Lending Desk");
            assertThat(reloadedProfile.email()).isEqualTo("media-desk@example.test");
            assertThat(reloadedProfile.supportedCategories()).containsExactly("media");

            var reloadedItems = itemService.findByOwnerId(savedProfileId);
            assertThat(reloadedItems).hasSize(1);
            assertThat(reloadedItems.get(0).id()).isEqualTo(savedItemId);
            assertThat(reloadedItems.get(0).assetName()).isEqualTo("Camera CAM-014");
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
}
