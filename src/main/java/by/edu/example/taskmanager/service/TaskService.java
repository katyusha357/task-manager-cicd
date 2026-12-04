
package by.edu.example.taskmanager.service;

import by.edu.example.taskmanager.exception.TaskNotFoundException;
import by.edu.example.taskmanager.model.Task;
import by.edu.example.taskmanager.model.TaskPriority;
import by.edu.example.taskmanager.model.TaskStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class TaskService {

    private final Map<Long, Task> tasks = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    public Task create(String title, String description, TaskPriority priority) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Название задачи не должно быть пустым");
        }

        long id = idGenerator.getAndIncrement();

        Task task = new Task(
                id,
                title.trim(),
                description == null ? "" : description.trim(),
                TaskStatus.NEW,
                priority == null ? TaskPriority.NORMAL : priority,
                Instant.now()
        );

        tasks.put(id, task);
        return task;
    }

    public List<Task> findAll() {
        return tasks.values()
                .stream()
                .sorted(Comparator.comparingLong(Task::id))
                .toList();
    }

    public List<Task> findByPriority(TaskPriority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Приоритет не должен быть пустым");
        }

        return tasks.values()
                .stream()
                .filter(task -> task.priority() == priority)
                .sorted(Comparator.comparingLong(Task::id))
                .toList();
    }

    public Task findById(long id) {
        Task task = tasks.get(id);

        if (task == null) {
            throw new TaskNotFoundException(id);
        }

        return task;
    }

    public Task changeStatus(long id, TaskStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Статус не должен быть пустым");
        }

        return tasks.compute(id, (key, oldTask) -> {
            if (oldTask == null) {
                throw new TaskNotFoundException(id);
            }

            return new Task(
                    oldTask.id(),
                    oldTask.title(),
                    oldTask.description(),
                    status,
                    oldTask.priority(),
                    oldTask.createdAt()
            );
        });
    }

    public Task changePriority(long id, TaskPriority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Приоритет не должен быть пустым");
        }

        return tasks.compute(id, (key, oldTask) -> {
            if (oldTask == null) {
                throw new TaskNotFoundException(id);
            }

            return new Task(
                    oldTask.id(),
                    oldTask.title(),
                    oldTask.description(),
                    oldTask.status(),
                    priority,
                    oldTask.createdAt()
            );
        });
    }

    public void delete(long id) {
        if (tasks.remove(id) == null) {
            throw new TaskNotFoundException(id);
        }
    }
}
