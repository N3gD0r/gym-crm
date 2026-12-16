package org.n3gd0r.crm.gym.adapters.ports.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.hateoas.Link;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class HypermediaIntegrationTest {
    private static final String API = "/api/v1";

    @Autowired private MockMvc mvc;

    @Test
    void traineeAssemblerLinksCanBeFollowed() throws Exception {
        var trainee = register("Simple", "Trainee", false);
        var trainer = register("Simple", "Coach", true);
        var profile = mvc.perform(authorized(get(trainee.profile()), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(trainee.profile().toString()))
                .andExpect(jsonPath("$._links.trainings.templated").value(true))
                .andExpect(jsonPath("$._links.status.href").value(trainee.profile() + "/status"))
                .andReturn();

        var emptyTrainings = Link.of(field(profile, "$._links.trainings.href")).expand().toUri();
        mvc.perform(authorized(get(emptyTrainings), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(emptyTrainings.toString()));

        mvc.perform(authorized(get(uri(profile, "unassigned-trainers")), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainers").isArray());
        var assignments = mvc.perform(authorized(put(uri(profile, "trainers")), trainee.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsernames\":[\"" + trainer.username() + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainers[0].username").value(trainer.username()))
                .andReturn();
        mvc.perform(authorized(get(uri(assignments, "profile")), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainers[0].username").value(trainer.username()));

        mvc.perform(get(trainee.profile())).andExpect(status().isUnauthorized());
        mvc.perform(authorized(get(trainee.profile()), trainer.token())).andExpect(status().isForbidden());
    }

    @Test
    void trainerAssemblerAndFilteredCollectionLinksCanBeFollowed() throws Exception {
        var trainee = register("Filtered", "Trainee", false);
        var trainer = register("Filtered", "Coach", true);
        mvc.perform(authorized(post(API + "/trainings"), trainer.token())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"traineeUsername":"%s","trainerUsername":"%s","trainingName":"Session",
                                "trainingDate":"2025-02-10","trainingDuration":45}
                                """.formatted(trainee.username(), trainer.username())))
                .andExpect(status().isOk());

        var profile = mvc.perform(authorized(get(trainer.profile()), trainer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value(trainer.profile().toString()))
                .andExpect(jsonPath("$._links.status.href").value(trainer.profile() + "/status"))
                .andReturn();
        var search = Link.of(field(profile, "$._links.trainings.href"))
                .expand(Map.of("traineeName", trainee.username())).toUri();
        var trainings = mvc.perform(authorized(get(search), trainer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainings[0].traineeName").value(trainee.username()))
                .andReturn();
        assertThat(uri(trainings, "self").getQuery()).contains("traineeName=" + trainee.username());
        mvc.perform(authorized(get(uri(trainings, "self")), trainer.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainings.length()").value(1));

        var filtered = mvc.perform(authorized(get(trainee.profile() + "/trainings"), trainee.token())
                        .param("periodFrom", "2025-01-01").param("periodTo", "2025-03-01")
                        .param("trainerName", "Filtered Coach").param("trainingType", "YOGA"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(uri(filtered, "self").getQuery()).contains("periodFrom=2025-01-01",
                "periodTo=2025-03-01", "trainerName=Filtered Coach", "trainingType=YOGA");
        mvc.perform(authorized(get(uri(filtered, "self")), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainings.length()").value(1));

        var types = mvc.perform(authorized(get(API + "/training-types"), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainingTypes").isArray())
                .andReturn();
        mvc.perform(authorized(get(uri(types, "self")), trainee.token())).andExpect(status().isOk());
    }

    @Test
    void linksPreserveVersionAndContextConfiguredThroughYaml() throws Exception {
        var trainee = register("Versioned", "Trainee", false);
        mvc.perform(authorized(get("/gym/api/1.0/trainees/" + trainee.username()).contextPath("/gym"),
                        trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/gym/api/1.0/trainees/" + trainee.username()));
    }

    @Test
    void assemblerLinksEncodeUsernames() throws Exception {
        var trainee = register("Space + Name", "Link", false);
        assertThat(trainee.profile().getRawPath()).contains("Space%20");
        mvc.perform(authorized(get(trainee.profile()), trainee.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(trainee.username()))
                .andExpect(jsonPath("$._links.self.href").value(trainee.profile().toString()));
    }

    private Account register(String first, String last, boolean trainer) throws Exception {
        var registration = mvc.perform(post(API + (trainer ? "/trainers" : "/trainees"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(trainer
                                ? "{\"firstName\":\"%s\",\"lastName\":\"%s\",\"specialization\":\"YOGA\"}"
                                        .formatted(first, last)
                                : "{\"firstName\":\"%s\",\"lastName\":\"%s\"}".formatted(first, last)))
                .andExpect(status().isCreated()).andReturn();
        var username = field(registration, "$.username");
        var profile = uri(registration, "self");
        assertThat(registration.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo(profile.toString());
        var login = mvc.perform(post(API + "/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}"""
                                .formatted(username, field(registration, "$.password"))))
                .andExpect(status().isOk()).andReturn();
        return new Account(username, profile, field(login, "$.accessToken"));
    }

    private static URI uri(MvcResult result, String rel) throws Exception {
        return URI.create(field(result, "$._links." + rel + ".href"));
    }

    private static String field(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private static MockHttpServletRequestBuilder authorized(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private record Account(String username, URI profile, String token) {
    }
}
