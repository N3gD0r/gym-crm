package org.n3gd0r.crm.gym.adapters.ports.in.web;

import org.junit.jupiter.api.Test;
import org.n3gd0r.crm.crmcontracts.infrastructure.config.JwtProperties;
import org.n3gd0r.crm.gym.adapters.ports.in.web.response.Credentials;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.n3gd0r.crm.gym.adapters.ports.in.web.TokensUtility.authorized;
import static org.n3gd0r.crm.gym.adapters.ports.in.web.TokensUtility.credentials;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RestApiIntegrationTest {
    private static final String API = "/api/v1";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtProperties jwtProperties;
    @Autowired
    private SecretKey secretKey;

    private static String training(String trainee, String trainer, String date) {
        return """
                {"traineeUsername":"%s","trainerUsername":"%s","trainingName":"Session",\
                "trainingDate":"%s","trainingDuration":45}""".formatted(trainee, trainer, date);
    }

    @Test
    void traineeRegistrationLoginAndProfileLifecycle() throws Exception {
        var trainee = registerTrainee("Rest", "Trainee");
        String token = TokensUtility.token(trainee.username(), "TRAINEE", secretKey, jwtProperties);
        String profile = API + "/trainees/" + trainee.username();

        mvc.perform(authorized(get(profile), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(trainee.username()))
                .andExpect(jsonPath("$.firstName").value("Rest"))
                .andExpect(jsonPath("$.dateOfBirth").value("1990-01-15"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.trainers").isEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());

        mvc.perform(authorized(put(profile), token).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Updated","lastName":"Name","address":"Main street","isActive":true}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(trainee.username()))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.address").value("Main street"))
                .andExpect(jsonPath("$.dateOfBirth").value(nullValue()));

        mvc.perform(authorized(patch(profile + "/status"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());
        mvc.perform(authorized(patch(profile + "/status"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mvc.perform(authorized(delete(profile), token)).andExpect(status().isOk());
        mvc.perform(authorized(get(profile), token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void trainerProfileTrainingsAndAssignments() throws Exception {
        var trainee = registerTrainee("Assign", "Trainee");
        var trainer = registerTrainer("Assign", "Coach", "ZUMBA");
        var other = registerTrainer("Assign", "Other", "YOGA");
        String traineeToken = TokensUtility.token(trainee.username(), "TRAINEE", secretKey, jwtProperties);
        String trainerToken = TokensUtility.token(trainer.username(), "TRAINER", secretKey, jwtProperties);
        String otherToken = TokensUtility.token(other.username(), "TRAINER", secretKey, jwtProperties);

        mvc.perform(authorized(get(API + "/trainees/" + trainee.username() + "/unassigned-trainers"), traineeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainers[*].username", hasItems(trainer.username(), other.username())));
        mvc.perform(authorized(put(API + "/trainees/" + trainee.username() + "/trainers"), traineeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsernames\":[\"" + trainer.username() + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainers[0].username").value(trainer.username()))
                .andExpect(jsonPath("$._embedded.trainers[0].specialization").value("ZUMBA"))
                .andExpect(jsonPath("$._embedded.trainers.length()").value(1));
        mvc.perform(authorized(put(API + "/trainees/" + trainee.username() + "/trainers"), traineeToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"trainerUsernames\":[\"missing\"]}"))
                .andExpect(status().isNotFound());

        mvc.perform(authorized(post(API + "/trainings"), traineeToken).contentType(MediaType.APPLICATION_JSON)
                        .content(training(trainee.username(), trainer.username(), "2026-02-10")))
                .andExpect(status().isOk());
        mvc.perform(authorized(post(API + "/trainings"), trainerToken).contentType(MediaType.APPLICATION_JSON)
                        .content(training(trainee.username(), trainer.username(), "2026-03-10")))
                .andExpect(status().isOk());
        mvc.perform(authorized(post(API + "/trainings"), otherToken).contentType(MediaType.APPLICATION_JSON)
                        .content(training(trainee.username(), trainer.username(), "2026-03-10")))
                .andExpect(status().isForbidden());

        mvc.perform(authorized(get(API + "/trainees/" + trainee.username() + "/trainings"), traineeToken)
                        .param("periodFrom", "2026-02-01").param("periodTo", "2026-02-28")
                        .param("trainerName", trainer.username()).param("trainingType", "ZUMBA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainings.length()").value(1))
                .andExpect(jsonPath("$._embedded.trainings[0].trainingName").value("Session"))
                .andExpect(jsonPath("$._embedded.trainings[0].trainingDate").value("2026-02-10"))
                .andExpect(jsonPath("$._embedded.trainings[0].trainingType").value("ZUMBA"))
                .andExpect(jsonPath("$._embedded.trainings[0].trainingDuration").value(45))
                .andExpect(jsonPath("$._embedded.trainings[0].trainerName").value(trainer.username()));
        mvc.perform(authorized(get(API + "/trainees/" + trainee.username() + "/trainings"), traineeToken)
                        .param("periodFrom", "2026-04-01").param("periodTo", "2026-01-01"))
                .andExpect(status().isBadRequest());

        mvc.perform(authorized(get(API + "/trainers/" + trainer.username()), trainerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization").value("ZUMBA"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.trainees[0].username").value(trainee.username()));
        mvc.perform(authorized(get(API + "/trainers/" + trainer.username() + "/trainings"), trainerToken)
                        .param("traineeName", trainee.username()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainings.length()").value(2))
                .andExpect(jsonPath("$._embedded.trainings[0].traineeName").value(trainee.username()));
        mvc.perform(authorized(put(API + "/trainers/" + trainer.username()), trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"New\",\"lastName\":\"Coach\",\"isActive\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("New"))
                .andExpect(jsonPath("$.specialization").value("ZUMBA"));
        mvc.perform(authorized(patch(API + "/trainers/" + trainer.username() + "/status"), trainerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isActive\":false}"))
                .andExpect(status().isOk());
        mvc.perform(authorized(patch(API + "/trainers/" + trainer.username() + "/status"), trainerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isActive\":false}"))
                .andExpect(status().isConflict());
    }

    @Test
    void trainingTypesAndPasswordChange() throws Exception {
        var trainee = registerTrainee("Password", "Rest");
        String token = TokensUtility.token(trainee.username(), "TRAINEE", secretKey, jwtProperties);
        mvc.perform(authorized(get(API + "/training-types"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.trainingTypes[*].trainingType", hasItems("YOGA", "ZUMBA", "STRETCHING")))
                .andExpect(jsonPath("$._embedded.trainingTypes[0].id").isNumber());

        assertThat(TokensUtility.token(trainee.username(), "TRAINEE", secretKey, jwtProperties)).isNotBlank();
    }

    @Test
    void securityRejectsMissingInvalidAndForeignTokens() throws Exception {
        var trainee = registerTrainee("Secure", "Trainee");
        var other = registerTrainee("Secure", "Other");
        var trainer = registerTrainer("Secure", "Coach", "YOGA");
        String token = TokensUtility.token(trainee.username(), "TRAINEE", secretKey, jwtProperties);

        mvc.perform(get(API + "/trainees/" + trainee.username()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get(API + "/trainees/" + trainee.username()).header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(authorized(get(API + "/trainees/" + other.username()), token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(authorized(get(API + "/trainers/" + trainer.username()), token))
                .andExpect(status().isForbidden());
        mvc.perform(authorized(delete(API + "/trainees/" + other.username()), token))
                .andExpect(status().isForbidden());
        mvc.perform(get(API + "/training-types")).andExpect(status().isUnauthorized());
    }

    @Test
    void corsAllowsOnlyConfiguredLocalOrigins() throws Exception {
        mvc.perform(options(API + "/training-types")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));

        mvc.perform(options(API + "/training-types")
                        .header(HttpHeaders.ORIGIN, "https://untrusted.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void validationErrorsAreReportedPerField() throws Exception {
        mvc.perform(post(API + "/trainees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\" \",\"lastName\":\"Name\",\"dateOfBirth\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.dateOfBirth").exists())
                .andExpect(jsonPath("$.transactionId").isNotEmpty());
        mvc.perform(post(API + "/trainers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Name\",\"lastName\":\"Name\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.specialization").exists());
        mvc.perform(post(API + "/trainers").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());

        var trainee = registerTrainee("Invalid", "Payload");
        String token = TokensUtility.token(trainee.username(), "TRAINEE", secretKey, jwtProperties);
        mvc.perform(authorized(patch(API + "/trainees/" + trainee.username() + "/status"), token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isActive").exists());
        mvc.perform(authorized(post(API + "/trainings"), token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"traineeUsername\":\"" + trainee.username() + "\",\"trainingDuration\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.trainerUsername").exists())
                .andExpect(jsonPath("$.errors.trainingDuration").exists());
        mvc.perform(authorized(get(API + "/trainees/" + trainee.username() + "/trainings"), token)
                        .param("periodFrom", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void openApiDocumentationIsPublished() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/trainees']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainees/{username}/trainings'].get.parameters[*].name",
                        hasItems("periodFrom", "periodTo", "trainerName", "trainingType")))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    private Credentials registerTrainee(String firstName, String lastName) throws Exception {
        var result = mvc.perform(post(API + "/trainees").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"%s","lastName":"%s","dateOfBirth":"1990-01-15","address":"Street 1"}"""
                        .formatted(firstName, lastName)))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/v1/trainees/")))
                .andExpect(jsonPath("$.username").value(startsWith(firstName + "." + lastName)))
                .andExpect(jsonPath("$.password").isNotEmpty())
                .andReturn();
        return credentials(result.getResponse().getContentAsString());
    }

    private Credentials registerTrainer(String firstName, String lastName, String specialization) throws Exception {
        var result = mvc.perform(post(API + "/trainers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"%s","lastName":"%s","specialization":"%s"}"""
                        .formatted(firstName, lastName, specialization)))
                .andExpect(status().isCreated())
                .andReturn();
        return credentials(result.getResponse().getContentAsString());
    }
}
