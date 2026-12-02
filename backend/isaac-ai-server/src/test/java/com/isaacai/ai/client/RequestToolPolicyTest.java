package com.isaacai.ai.client;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class RequestToolPolicyTest {
    @Test
    void informationRequestsExposeNoTools() {
        assertTrue(RequestToolPolicy.allowed("What is the Project Orion budget, scheduled launch date, and internal project reference code?").isEmpty());
        assertTrue(RequestToolPolicy.allowed("How do I create a task?").isEmpty());
        assertTrue(RequestToolPolicy.allowed("Do not create a task.").isEmpty());
    }

    @Test
    void explicitCommandsExposeOnlyRequestedTools() {
        assertEquals(Set.of("createTask"), RequestToolPolicy.allowed("Create a task titled \"Review\"."));
        assertEquals(Set.of("completeTask"), RequestToolPolicy.allowed("Mark the task \"Review\" as complete."));
        assertEquals(Set.of("calculate"), RequestToolPolicy.allowed("Use the calculator tool to calculate 123 * 456."));
        assertEquals(Set.of("listTasks"), RequestToolPolicy.allowed("Use the list_tasks tool to retrieve all my tasks."));
        assertEquals(Set.of("createTask"), RequestToolPolicy.allowed("What is the Orion budget?; create a task based on the document."));
    }
}
