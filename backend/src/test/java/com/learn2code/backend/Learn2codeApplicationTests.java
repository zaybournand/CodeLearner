package com.learn2code.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import com.learn2code.backend.common.config.SecurityConfig;
import com.learn2code.backend.auth.controller.AuthController;
import com.learn2code.backend.auth.service.*;
import com.learn2code.backend.auth.dto.LoginResponseDTO;
import com.learn2code.backend.user.controller.UserController;
import com.learn2code.backend.user.model.User;
import com.learn2code.backend.user.service.UserService;
import com.learn2code.backend.roadmap.controller.RoadmapController;
import com.learn2code.backend.roadmap.service.RoadmapService;
import com.learn2code.backend.resource.controller.ResourceController;
import com.learn2code.backend.resource.service.ResourceService;
import com.learn2code.backend.dashboard.controller.DashboardController;
import com.learn2code.backend.dashboard.service.DashboardService;
import com.learn2code.backend.chat.controller.ChatController;
import com.learn2code.backend.chat.service.ChatService;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers={AuthController.class,UserController.class,RoadmapController.class,ResourceController.class,DashboardController.class,ChatController.class})
@Import({SecurityConfig.class, CurrentUser.class})
class Learn2codeApplicationTests {
 @Autowired MockMvc mvc;
 @MockitoBean UserDetailsService details;
 @MockitoBean UserService users;
 @MockitoBean AuthService auth;
 @MockitoBean RoadmapService roadmaps;
 @MockitoBean ResourceService resources;
 @MockitoBean DashboardService dashboard;
 @MockitoBean ChatService chats;
 @MockitoBean com.learn2code.backend.chat.service.ChatCommands chatCommands;
 @MockitoBean com.learn2code.backend.roadmap.service.ProgressCommands progressCommands;
 private User owner;
 @BeforeEach void setup() {
  owner=new User(); owner.setId(1L); owner.setUsername("owner"); owner.setEmail("owner@example.com"); owner.setPassword("secret-hash"); owner.setRole("USER");
  when(users.findByEmail("owner@example.com")).thenReturn(owner);
  when(users.findById(1L)).thenReturn(owner);
 }
 @Test void anonymousSessionIsUnauthorized() throws Exception { mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized()); }
 @Test void sessionReturnsAuthenticatedIdentity() throws Exception {
  when(auth.loginUser(any())).thenReturn(new LoginResponseDTO(1L,owner.getEmail(),owner.getUsername(),owner.getRole()));
  mvc.perform(get("/api/v1/auth/me").with(user(owner.getEmail()))).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.password").doesNotExist());
 }
 @Test void csrfTokenIsAvailableBeforeLogin() throws Exception { mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty()); }
 @Test void mutationWithoutCsrfIsForbidden() throws Exception {
  mvc.perform(put("/api/v1/roadmaps/5/progress").with(user(owner.getEmail()))).andExpect(status().isForbidden()); verifyNoInteractions(roadmaps);
 }
 @Test void cannotReadAnotherUser() throws Exception { mvc.perform(get("/api/v1/users/2").with(user(owner.getEmail()))).andExpect(status().isForbidden()); verify(users,never()).findById(2L); }
 @Test void cannotChangeAnotherUsersPassword() throws Exception {
  mvc.perform(put("/api/v1/users/2").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content("{\"username\":\"other\",\"email\":\"other@example.com\",\"password\":\"changed123\"}"))
   .andExpect(status().isForbidden()); verify(users,never()).updateUser(anyLong(),any());
 }
 @Test void ownProfileNeverExposesPassword() throws Exception { mvc.perform(get("/api/v1/users/1").with(user(owner.getEmail()))).andExpect(status().isOk()).andExpect(jsonPath("$.password").doesNotExist()); }
 @Test void regularUserCannotListOrDeleteUsers() throws Exception {
  mvc.perform(get("/api/v1/users").with(user(owner.getEmail()))).andExpect(status().isForbidden());
  mvc.perform(delete("/api/v1/users/2").with(user(owner.getEmail())).with(csrf())).andExpect(status().isForbidden());
 }
 @Test void onlyAdminCanCreateRoadmaps() throws Exception {
  String body="{\"topic\":\"react\",\"title\":\"Basics\",\"description\":\"Start here\",\"stepOrder\":1}";
  mvc.perform(post("/api/v1/roadmaps").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content(body)).andExpect(status().isForbidden());
  mvc.perform(post("/api/v1/roadmaps").with(user("admin").roles("ADMIN")).with(csrf()).contentType("application/json").content(body)).andExpect(status().isOk());
  verify(roadmaps,times(1)).saveStep(isNull(),any());
 }
 @Test void onlyAdminCanEditAndDeleteRoadmaps() throws Exception {
  String body="{\"topic\":\"react\",\"title\":\"Basics\",\"stepOrder\":1}";
  mvc.perform(put("/api/v1/roadmaps/5").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content(body)).andExpect(status().isForbidden());
  mvc.perform(delete("/api/v1/roadmaps/5").with(user(owner.getEmail())).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(put("/api/v1/roadmaps/5").with(user("admin").roles("ADMIN")).with(csrf()).contentType("application/json").content(body)).andExpect(status().isOk());
  mvc.perform(delete("/api/v1/roadmaps/5").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isOk());
 }
 @Test void progressIgnoresForgedUserId() throws Exception {
  mvc.perform(put("/api/v1/roadmaps/5/progress").with(user(owner.getEmail())).with(csrf()).contentType("application/json").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001").content("{\"completed\":true,\"userId\":999}")) .andExpect(status().isOk());
  verify(progressCommands).set(eq(1L),eq(5L),anyString(),argThat(request -> request.completed()));
 }
 @Test void publicRoadmapDoesNotExposeRequestedUsersProgress() throws Exception {
  mvc.perform(get("/api/v1/roadmaps/react?userId=999")).andExpect(status().isOk()); verify(roadmaps).getRoadmapForUser("react",null);
 }
 @Test void dashboardUsesSessionOwner() throws Exception {
  mvc.perform(get("/api/v1/dashboard/stats?userId=999").with(user(owner.getEmail()))).andExpect(status().isOk()); verify(dashboard).getUserStats(1L);
 }
 @Test void ratingUsesSessionOwner() throws Exception {
  mvc.perform(put("/api/v1/resources/5/rate").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content("{\"score\":8,\"userId\":999}")).andExpect(status().isOk()); verify(resources).rateResource(5L,8,1L);
 }
 @Test void invalidRatingsAreRejected() throws Exception {
  mvc.perform(put("/api/v1/resources/5/rate").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content("{\"score\":100}")).andExpect(status().isBadRequest()); verifyNoInteractions(resources);
 }
 @Test void regularUserCannotCreateResources() throws Exception {
  mvc.perform(post("/api/v1/resources").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content("{\"title\":\"Docs\",\"url\":\"https://example.com\",\"topic\":\"react\"}")).andExpect(status().isForbidden());
 }
 @Test void chatIgnoresForgedSender() throws Exception {
  mvc.perform(post("/api/v1/chat").header("Idempotency-Key", "00000000-0000-0000-0000-000000000001").with(user(owner.getEmail())).with(csrf()).contentType("application/json").content("{\"message\":\"Hello\",\"topic\":\"react\",\"sender\":\"admin\"}")).andExpect(status().isOk());
  verify(chatCommands).create(eq(1L),eq("owner"),anyString(),argThat(request -> request.topic().equals("react")));
 }
 @Test void websocketHandshakeRequiresLogin() throws Exception { mvc.perform(get("/ws/info")).andExpect(status().isUnauthorized()); }
 @Test void registrationValidatesInput() throws Exception {
  mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content("{\"email\":\"invalid\",\"password\":\"x\"}")).andExpect(status().isBadRequest()); verifyNoInteractions(auth);
 }

 @Test void loginRotatesSessionAndLogoutInvalidatesIt() throws Exception {
  when(details.loadUserByUsername(owner.getEmail())).thenReturn(
   org.springframework.security.core.userdetails.User.withUsername(owner.getEmail())
    .password(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("password123")).roles("USER").build());
  when(auth.loginUser(any())).thenReturn(new LoginResponseDTO(1L,owner.getEmail(),owner.getUsername(),owner.getRole()));
  var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
  var tokenResult=mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
  var token=mapper.readTree(tokenResult.getResponse().getContentAsString());
  var session=(org.springframework.mock.web.MockHttpSession)tokenResult.getRequest().getSession();
  String oldSessionId=session.getId();
  mvc.perform(post("/api/v1/auth/login").session(session).header(token.get("headerName").asText(),token.get("token").asText())
   .contentType("application/json").content("{\"email\":\"owner@example.com\",\"password\":\"password123\"}"))
   .andExpect(status().isOk());
  org.junit.jupiter.api.Assertions.assertNotEquals(oldSessionId,session.getId());
  mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isOk());
  mvc.perform(post("/api/v1/auth/logout").session(session).header(token.get("headerName").asText(),token.get("token").asText())).andExpect(status().isOk());
  org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
  mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
 }
}
