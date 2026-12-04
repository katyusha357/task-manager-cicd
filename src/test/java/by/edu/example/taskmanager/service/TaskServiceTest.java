
package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.exception.TaskNotFoundException;
import by.edu.example.taskmanager.model.Task;
import by.edu.example.taskmanager.model.TaskPriority;
import by.edu.example.taskmanager.model.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaskServiceTest {

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService();
    }

    @Test
    void createAssignsIdNormalizesTextAndDefaultsPriority() {
        Task task = service.create("  Test  ", "  Description  ", null);

        assertEquals(999, task.id());
        assertEquals("Test", task.title());
        assertEquals("Description", task.description());
        assertEquals(TaskPriority.NORMAL, task.priority());
        assertEquals(TaskStatus.NEW, task.status());
    }

    @Test
    void createAcceptsEachPriority() {
        for (TaskPriority priority : TaskPriority.values()) {
            Task task = service.create("Test", "", priority);
            assertEquals(priority, task.priority());
        }
    }

    @Test
    void createTreatsNullPriorityAsNormal() {
        Task task = service.create("Test", "", null);
        assertEquals(TaskPriority.NORMAL, task.priority());
    }

    @Test
    void createRejectsBlankTitle() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.create("  ", "", null)
        );
    }

    @Test
    void findAllReturnsTasksOrderedById() {
        service.create("First", "", null);
        service.create("Second", "", null);
        service.create("Third", "", null);

        List<Task> tasks = service.findAll();

        assertEquals(3, tasks.size());
        assertEquals(1, tasks.get(0).id());
        assertEquals(2, tasks.get(1).id());
        assertEquals(3, tasks.get(2).id());
    }

    @Test
    void findByPriorityReturnsOnlyMatchingTasksInIdOrder() {
        service.create("Low", "", TaskPriority.LOW);
        service.create("High", "", TaskPriority.HIGH);
        service.create("Low 2", "", TaskPriority.LOW);

        List<Task> tasks = service.findByPriority(TaskPriority.LOW);

        assertEquals(2, tasks.size());
        assertEquals(1, tasks.get(0).id());
        assertEquals(3, tasks.get(1).id());
    }

    @Test
    void findByPriorityReturnsEmptyListWhenNoTasksMatch() {
        service.create("Low", "", TaskPriority.LOW);

        assertTrue(service.findByPriority(TaskPriority.HIGH).isEmpty());
    }

    @Test
    void findByPriorityRejectsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByPriority(null)
        );
    }

    @Test
    void findByIdThrowsForUnknownTask() {
        assertThrows(
                TaskNotFoundException.class,
                () -> service.findById(100)
        );
    }

    @Test
    void changeStatusPreservesPriority() {
        Task created = service.create("Test", "", TaskPriority.HIGH);

        Task updated = service.changeStatus(
                created.id(),
                TaskStatus.DONE
        );

        assertEquals(TaskStatus.DONE, updated.status());
        assertEquals(TaskPriority.HIGH, updated.priority());
    }

    @Test
    void changePriorityPreservesStatusAndOtherFields() {
        Task created = service.create("Test", "Description", TaskPriority.LOW);
        service.changeStatus(created.id(), TaskStatus.IN_PROGRESS);

        Task updated = service.changePriority(
                created.id(),
                TaskPriority.HIGH
        );

        assertEquals(TaskPriority.HIGH, updated.priority());
        assertEquals(TaskStatus.IN_PROGRESS, updated.status());
        assertEquals(created.title(), updated.title());
        assertEquals(created.description(), updated.description());
        assertEquals(created.createdAt(), updated.createdAt());
    }

    @Test
    void changePriorityRejectsNull() {
        Task task = service.create("Test", "", TaskPriority.LOW);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.changePriority(task.id(), null)
        );
    }

    @Test
    void changePriorityThrowsForUnknownTask() {
        assertThrows(
                TaskNotFoundException.class,
                () -> service.changePriority(100, TaskPriority.HIGH)
        );
    }

    @Test
    void deleteRemovesExistingTask() {
        Task task = service.create("Test", "", null);

        service.delete(task.id());

        assertTrue(service.findAll().isEmpty());
    }
}
