
package by.edu.example.taskmanager.web;

import by.edu.example.taskmanager.dto.CreateTaskRequest;
import by.edu.example.taskmanager.dto.UpdateTaskPriorityRequest;
import by.edu.example.taskmanager.dto.UpdateTaskStatusRequest;
import by.edu.example.taskmanager.model.Task;
import by.edu.example.taskmanager.model.TaskPriority;
import by.edu.example.taskmanager.model.TaskStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.everyItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createAndReadTaskThroughHttp() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Test task",
                                  "description": "Description"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Test task")))
                .andExpect(jsonPath("$.priority", is("NORMAL")));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title", is("Test task")));
    }

    @Test
    void createSupportsAllThreePriorityValues() throws Exception {
        for (String priority : new String[]{"LOW", "NORMAL", "HIGH"}) {
            mockMvc.perform(post("/api/tasks")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "title": "Priority test",
                                      "priority": "%s"
                                    }
                                    """.formatted(priority)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.priority", is(priority)));
        }
    }

    @Test
    void createWithoutPriorityUsesNormal() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Default priority"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority", is("NORMAL")));
    }


    @Test
    void filterByPriorityReturnsOnlyMatchingTasks() throws Exception {
        createTask("Low task", "LOW");
        createTask("High task", "HIGH");

        mockMvc.perform(get("/api/tasks")
                        .param("priority", "LOW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].priority", everyItem(is("LOW"))));
    }


    @Test
    void unknownPriorityInQueryReturnsBadRequestApiError() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("priority", "URGENT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }

    @Test
    void patchChangesPriorityAndPreservesStatus() throws Exception {
        long id = createTask("Test", "LOW");

        mockMvc.perform(patch("/api/tasks/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PROGRESS"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/tasks/{id}/priority", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priority": "HIGH"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority", is("HIGH")))
                .andExpect(jsonPath("$.status", is("IN_PROGRESS")));
    }

    @Test
    void patchNullPriorityReturnsBadRequest() throws Exception {
        long id = createTask("Test", "LOW");

        mockMvc.perform(patch("/api/tasks/{id}/priority", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priority": null}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownPriorityInJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Test", "priority": "URGENT"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankTitleReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "   "}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownTaskReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/tasks/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void patchChangesTaskStatusWithoutLosingPriority() throws Exception {
        long id = createTask("Test", "HIGH");

        mockMvc.perform(patch("/api/tasks/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DONE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DONE")))
                .andExpect(jsonPath("$.priority", is("HIGH")));
    }


    private long createTask(String title, String priority) throws Exception {
        String response = mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "title": "%s",
                              "priority": "%s"
                            }
                            """.formatted(title, priority)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .addModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                .build()
                .readValue(response, Task.class)
                .id();
    }

}
