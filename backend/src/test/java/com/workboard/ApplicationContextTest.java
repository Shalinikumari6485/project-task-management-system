package com.workboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockMultipartFile;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={
 "spring.datasource.url=jdbc:h2:mem:workboardtest;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa",
 "spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=create-drop",
 "spring.flyway.enabled=false",
 "app.demo-seed=true",
 "app.uploads.directory=/tmp/workboard-audit-uploads",
 "app.jwt.secret=test-signing-key-with-at-least-32-characters-long"
})
@AutoConfigureMockMvc
class ApplicationContextTest {
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper mapper;

 @Test void applicationStartsAndHealthRouteResponds() throws Exception {
  mvc.perform(get("/api/v1/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ok"));
  mvc.perform(get("/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.openapi").exists());
  mvc.perform(get("/api/v1/dashboard")).andExpect(status().isForbidden());
 }

 @Test void signupCreatesMemberAndLoginReturnsBearerToken() throws Exception {
  mvc.perform(post("/api/v1/auth/register").contentType(APPLICATION_JSON).content("{\"name\":\"Taylor Test\",\"email\":\"taylor@example.test\",\"password\":\"StrongPass!123\",\"role\":\"ADMIN\"}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.user.role").value("MEMBER")).andExpect(jsonPath("$.token").isNotEmpty());
  String member=token("taylor@example.test","StrongPass!123");
  mvc.perform(get("/api/v1/me").header("Authorization","Bearer "+member)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("taylor@example.test"));
  mvc.perform(get("/api/v1/users").header("Authorization","Bearer "+member)).andExpect(status().isForbidden());
 }

 @Test void jwtRoleProjectTaskCommentsSearchPaginationDashboardAndPersistence() throws Exception {
  String admin=token("admin@workboard.local","WorkboardDemo!2026");
  String member=token("leo@workboard.local","WorkboardDemo!2026");
  String projectBody="{\"name\":\"Audit Workflow Project\",\"description\":\"API workflow test\",\"status\":\"ACTIVE\",\"color\":\"#5266D5\",\"managerId\":1,\"memberIds\":[2,3]}";
  String projectJson=mvc.perform(post("/api/v1/projects").header("Authorization","Bearer "+admin).contentType(APPLICATION_JSON).content(projectBody))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Audit Workflow Project")).andReturn().getResponse().getContentAsString();
  long projectId=mapper.readTree(projectJson).get("id").asLong();
  mvc.perform(get("/api/v1/projects").header("Authorization","Bearer "+admin).param("q","Audit Workflow").param("page","0").param("size","1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(projectId)).andExpect(jsonPath("$.totalElements").value(1));
  mvc.perform(get("/api/v1/projects/"+projectId).header("Authorization","Bearer "+member)).andExpect(status().isOk());
  mvc.perform(post("/api/v1/projects").header("Authorization","Bearer "+member).contentType(APPLICATION_JSON).content(projectBody)).andExpect(status().isForbidden());
  mvc.perform(get("/api/v1/users").header("Authorization","Bearer "+admin)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").exists());
  String taskBody="{\"title\":\"Audit Workflow Task\",\"description\":\"Verify persistence\",\"projectId\":"+projectId+",\"assigneeId\":2,\"status\":\"TODO\",\"priority\":\"HIGH\",\"dueDate\":\"2027-01-15\"}";
  String taskJson=mvc.perform(post("/api/v1/tasks").header("Authorization","Bearer "+admin).contentType(APPLICATION_JSON).content(taskBody))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Audit Workflow Task")).andReturn().getResponse().getContentAsString();
  long taskId=mapper.readTree(taskJson).get("id").asLong();
  MockMultipartFile textFile=new MockMultipartFile("file","handoff.txt","text/plain","handoff notes".getBytes(java.nio.charset.StandardCharsets.UTF_8));
  String attachmentJson=mvc.perform(multipart("/api/v1/tasks/"+taskId+"/attachments").file(textFile).header("Authorization","Bearer "+admin))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.fileName").value("handoff.txt")).andExpect(jsonPath("$.contentType").value("text/plain")).andExpect(jsonPath("$.sizeBytes").value(13)).andExpect(jsonPath("$.createdAt").isNotEmpty()).andReturn().getResponse().getContentAsString();
  long attachmentId=mapper.readTree(attachmentJson).get("id").asLong();
  mvc.perform(get("/api/v1/tasks/"+taskId+"/attachments").header("Authorization","Bearer "+member)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(attachmentId));
  mvc.perform(get("/api/v1/tasks/attachments/"+attachmentId+"/download").header("Authorization","Bearer "+member)).andExpect(status().isOk()).andExpect(content().contentType("text/plain")).andExpect(content().string("handoff notes"));
  String outsider=token("noah@workboard.local","WorkboardDemo!2026");
  mvc.perform(get("/api/v1/tasks/"+taskId+"/attachments").header("Authorization","Bearer "+outsider)).andExpect(status().isForbidden());
  MockMultipartFile invalidFile=new MockMultipartFile("file","payload.html","text/html","<script>bad</script>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
  mvc.perform(multipart("/api/v1/tasks/"+taskId+"/attachments").file(invalidFile).header("Authorization","Bearer "+admin)).andExpect(status().isBadRequest());
  MockMultipartFile spoofedFile=new MockMultipartFile("file","payload.png","image/png","not a PNG".getBytes(java.nio.charset.StandardCharsets.UTF_8));
  mvc.perform(multipart("/api/v1/tasks/"+taskId+"/attachments").file(spoofedFile).header("Authorization","Bearer "+admin)).andExpect(status().isBadRequest());
  String auditJson=mvc.perform(get("/api/v1/audit").header("Authorization","Bearer "+admin).param("page","0").param("size","100"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray()).andReturn().getResponse().getContentAsString();
  assertTrue(auditJson.contains("PROJECT_CREATED"));assertTrue(auditJson.contains("TASK_CREATED"));assertTrue(auditJson.contains("TASK_ASSIGNED"));
  mvc.perform(get("/api/v1/audit").header("Authorization","Bearer "+member)).andExpect(status().isForbidden());
  mvc.perform(get("/api/v1/tasks").header("Authorization","Bearer "+admin).param("q","Audit Workflow").param("page","0").param("size","1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(taskId)).andExpect(jsonPath("$.totalElements").value(1));
  mvc.perform(post("/api/v1/tasks").header("Authorization","Bearer "+member).contentType(APPLICATION_JSON).content(taskBody)).andExpect(status().isCreated());
  mvc.perform(post("/api/v1/tasks/"+taskId+"/comments").header("Authorization","Bearer "+member).contentType(APPLICATION_JSON).content("{\"body\":\"Verified from the member account\"}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.body").value("Verified from the member account"));
  mvc.perform(get("/api/v1/tasks/"+taskId+"/comments").header("Authorization","Bearer "+admin)).andExpect(status().isOk()).andExpect(jsonPath("$[0].author.email").value("leo@workboard.local"));
  mvc.perform(put("/api/v1/tasks/"+taskId).header("Authorization","Bearer "+member).contentType(APPLICATION_JSON).content("{\"status\":\"IN_PROGRESS\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
  mvc.perform(put("/api/v1/tasks/"+taskId).header("Authorization","Bearer "+admin).contentType(APPLICATION_JSON).content("{\"assigneeId\":3}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.assignee.id").value(3));
  mvc.perform(get("/api/v1/tasks/"+taskId).header("Authorization","Bearer "+admin)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
  mvc.perform(get("/api/v1/dashboard").header("Authorization","Bearer "+admin)).andExpect(status().isOk()).andExpect(jsonPath("$.projectCount").isNumber()).andExpect(jsonPath("$.taskByStatus").isArray()).andExpect(jsonPath("$.upcomingDeadlines").isArray());
  mvc.perform(put("/api/v1/projects/"+projectId).header("Authorization","Bearer "+admin).contentType(APPLICATION_JSON).content(projectBody.replace("Audit Workflow Project","Audit Workflow Revised")))
   .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Audit Workflow Revised"));
  mvc.perform(delete("/api/v1/tasks/"+taskId).header("Authorization","Bearer "+admin)).andExpect(status().isNoContent());
  mvc.perform(delete("/api/v1/projects/"+projectId).header("Authorization","Bearer "+admin)).andExpect(status().isNoContent());
  String finalAudit=mvc.perform(get("/api/v1/audit").header("Authorization","Bearer "+admin).param("page","0").param("size","100"))
   .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  assertTrue(finalAudit.contains("PROJECT_UPDATED"));assertTrue(finalAudit.contains("PROJECT_DELETED"));assertTrue(finalAudit.contains("TASK_UPDATED"));assertTrue(finalAudit.contains("TASK_ASSIGNED"));assertTrue(finalAudit.contains("TASK_DELETED"));
 }

 private String token(String email,String password) throws Exception {
  MvcResult result=mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content("{\"email\":\""+email+"\",\"password\":\""+password+"\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer")).andReturn();
  JsonNode json=mapper.readTree(result.getResponse().getContentAsString());
  return json.get("token").asText();
 }
}
