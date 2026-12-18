package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Exercises every endpoint through HTTP, validation, services, and a real (in-memory) database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampusEquipmentLendingApplicationTests {

    private static final String MEDIA_DESK = """
            {"deskName": "Media Lab Lending Desk", "email": "media-desk@example.test",
             "equipmentSummary": "Camera and audio equipment", "supportedCategories": ["media"]}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EquipmentItemRepository items;
    @Autowired
    private LendingDeskProfileRepository profiles;

    @BeforeEach
    void emptyDatabase() {
        items.deleteAll();
        profiles.deleteAll();
    }

    // ---------- profiles ----------

    @Test
    void createsAndReadsProfile() throws Exception {
        long id = createProfile(MEDIA_DESK);

        mvc.perform(get("/api/profiles/" + id)).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id": %d, "deskName": "Media Lab Lending Desk", "email": "media-desk@example.test",
                         "equipmentSummary": "Camera and audio equipment", "supportedCategories": ["media"]}"""
                        .formatted(id), JsonCompareMode.STRICT));
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void emptyListsReturnEmptyArrays() throws Exception {
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void replacesWholeProfileAndKeepsId() throws Exception {
        long id = createProfile(MEDIA_DESK);

        send(put("/api/profiles/" + id), """
                {"id": 999, "deskName": "Robotics Desk", "email": "robotics@example.test",
                 "equipmentSummary": "Arduino kits", "supportedCategories": ["robotics", "tools"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.deskName").value("Robotics Desk"))
                .andExpect(jsonPath("$.email").value("robotics@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Arduino kits"))
                .andExpect(jsonPath("$.supportedCategories", contains("robotics", "tools")));
        mvc.perform(get("/api/profiles/search").param("tag", "media")).andExpect(content().json("[]"));
    }

    @Test
    void replaceRejectsPartialProfile() throws Exception {
        long id = createProfile(MEDIA_DESK);
        send(put("/api/profiles/" + id), "{\"deskName\": \"Only a name\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        long id = createProfile(MEDIA_DESK);

        send(patch("/api/profiles/" + id), "{\"deskName\": \"Renamed\", \"email\": null}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/profiles/" + id))
                .andExpect(jsonPath("$.deskName").value("Renamed"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Camera and audio equipment"))
                .andExpect(jsonPath("$.supportedCategories", contains("media")));
    }

    @Test
    void duplicateEmailConflictsOnEveryWrite() throws Exception {
        createProfile(MEDIA_DESK);
        long other = createProfile(MEDIA_DESK.replace("media-desk@", "other@"));
        String sameEmail = MEDIA_DESK.replace("media-desk@example.test", "MEDIA-Desk@Example.Test");

        send(post("/api/profiles"), sameEmail).andExpect(status().isConflict());
        send(put("/api/profiles/" + other), sameEmail).andExpect(status().isConflict());
        send(patch("/api/profiles/" + other), "{\"email\": \"Media-Desk@example.test\"}")
                .andExpect(status().isConflict());
        mvc.perform(get("/api/profiles/" + other)).andExpect(jsonPath("$.email").value("other@example.test"));
    }

    @Test
    void profileCanKeepItsOwnEmail() throws Exception {
        long id = createProfile(MEDIA_DESK);
        send(put("/api/profiles/" + id), MEDIA_DESK).andExpect(status().isOk());
        send(patch("/api/profiles/" + id), "{\"email\": \"MEDIA-DESK@example.test\"}").andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "not json",
        "{\"deskName\": \" \", \"email\": \"a@example.test\", \"equipmentSummary\": \"x\", \"supportedCategories\": [\"a\"]}",
        "{\"deskName\": \"A\", \"email\": \"nope\", \"equipmentSummary\": \"x\", \"supportedCategories\": [\"a\"]}",
        "{\"deskName\": \"A\", \"email\": \"a@example.test\", \"equipmentSummary\": \"x\", \"supportedCategories\": []}",
        "{\"deskName\": \"A\", \"email\": \"a@example.test\", \"equipmentSummary\": \"x\", \"supportedCategories\": [\" \"]}",
        "{\"deskName\": \"A\", \"email\": \"a@example.test\", \"equipmentSummary\": \"x\", \"supportedCategories\": [null]}"
    })
    void rejectsInvalidProfile(String body) throws Exception {
        send(post("/api/profiles"), body).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"deskName\": \"  \"}", "{\"email\": \"nope\"}", "{\"email\": \"\"}", "{\"supportedCategories\": []}"
    })
    void rejectsInvalidProfilePatch(String body) throws Exception {
        long id = createProfile(MEDIA_DESK);
        send(patch("/api/profiles/" + id), body).andExpect(status().isBadRequest());
    }

    @Test
    void missingProfileReturns404() throws Exception {
        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        send(put("/api/profiles/999999"), MEDIA_DESK).andExpect(status().isNotFound());
        send(patch("/api/profiles/999999"), "{}").andExpect(status().isNotFound());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
    }

    // ---------- listings ----------

    @Test
    void sampleWalkthrough() throws Exception {
        long owner = createProfile(MEDIA_DESK);
        long item = createCamera(owner);

        mvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains((int) owner)));
        mvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains((int) item)));
        mvc.perform(get("/api/listings/by-owner/" + owner)).andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"id": %d, "assetName": "Camera CAM-014",
                          "description": "Mirrorless camera kit with battery and bag",
                          "categories": ["camera"], "ownerId": %d}]""".formatted(item, owner),
                        JsonCompareMode.STRICT));
    }

    @Test
    void searchMatchesCompleteTagsOnceAndRejectsBlank() throws Exception {
        long owner = createProfile(MEDIA_DESK);
        send(post("/api/listings"), camera(owner).replace("[\"camera\"]", "[\"Camera\", \"CAMERA \", \"video\"]"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.categories", contains("camera", "video")));

        mvc.perform(get("/api/listings/search").param("tag", "camera")).andExpect(jsonPath("$", hasSize(1)));
        for (String tag : new String[] {"cam", "%", "camer_"}) {
            mvc.perform(get("/api/listings/search").param("tag", tag))
                    .andExpect(status().isOk()).andExpect(content().json("[]"));
        }
        for (String resource : new String[] {"profiles", "listings"}) {
            mvc.perform(get("/api/" + resource + "/search").param("tag", " ")).andExpect(status().isBadRequest());
            mvc.perform(get("/api/" + resource + "/search")).andExpect(status().isBadRequest());
        }
    }

    @Test
    void ownerLookupSeparatesNoListingsFromNoOwner() throws Exception {
        long owner = createProfile(MEDIA_DESK);
        mvc.perform(get("/api/listings/by-owner/" + owner)).andExpect(status().isOk())
                .andExpect(content().json("[]"));
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
    }

    @Test
    void replacesWholeListingIncludingOwner() throws Exception {
        long owner = createProfile(MEDIA_DESK);
        long newOwner = createProfile(MEDIA_DESK.replace("media-desk@", "other@"));
        long item = createCamera(owner);

        send(put("/api/listings/" + item), """
                {"assetName": "Mic MIC-002", "description": "Shotgun mic", "categories": ["audio"], "ownerId": %d}"""
                .formatted(newOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(item))
                .andExpect(jsonPath("$.assetName").value("Mic MIC-002"))
                .andExpect(jsonPath("$.description").value("Shotgun mic"))
                .andExpect(jsonPath("$.categories", contains("audio")))
                .andExpect(jsonPath("$.ownerId").value(newOwner));
        mvc.perform(get("/api/listings/by-owner/" + owner)).andExpect(content().json("[]"));
        send(put("/api/listings/" + item), "{\"assetName\": \"Partial\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchesListingFieldsIndependently() throws Exception {
        long owner = createProfile(MEDIA_DESK);
        long newOwner = createProfile(MEDIA_DESK.replace("media-desk@", "other@"));
        long item = createCamera(owner);

        send(patch("/api/listings/" + item), "{\"description\": \"Body only\", \"ownerId\": null}")
                .andExpect(status().isOk());
        send(patch("/api/listings/" + item), "{\"ownerId\": %d}".formatted(newOwner)).andExpect(status().isOk());

        mvc.perform(get("/api/listings/" + item))
                .andExpect(jsonPath("$.assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.description").value("Body only"))
                .andExpect(jsonPath("$.categories", contains("camera")))
                .andExpect(jsonPath("$.ownerId").value(newOwner));
        send(patch("/api/listings/" + item), "{\"assetName\": \" \"}").andExpect(status().isBadRequest());
    }

    @Test
    void unknownOwnerOrListingReturns404() throws Exception {
        long owner = createProfile(MEDIA_DESK);
        long item = createCamera(owner);

        send(post("/api/listings"), camera(999999)).andExpect(status().isNotFound());
        send(put("/api/listings/" + item), camera(999999)).andExpect(status().isNotFound());
        send(patch("/api/listings/" + item), "{\"ownerId\": 999999}").andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        send(put("/api/listings/999999"), camera(owner)).andExpect(status().isNotFound());
        send(patch("/api/listings/999999"), "{}").andExpect(status().isNotFound());
    }

    @Test
    void listingRequiresOwnerId() throws Exception {
        send(post("/api/listings"), "{\"assetName\": \"A\", \"description\": \"b\", \"categories\": [\"c\"]}")
                .andExpect(status().isBadRequest());
    }

    // ---------- helpers ----------

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createProfile(String body) throws Exception {
        return createdId(send(post("/api/profiles"), body));
    }

    private long createCamera(long ownerId) throws Exception {
        return createdId(send(post("/api/listings"), camera(ownerId)));
    }

    private static long createdId(ResultActions result) throws Exception {
        String json = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String camera(long ownerId) {
        return """
                {"assetName": "Camera CAM-014", "description": "Mirrorless camera kit with battery and bag",
                 "categories": ["camera"], "ownerId": %d}""".formatted(ownerId);
    }
}
