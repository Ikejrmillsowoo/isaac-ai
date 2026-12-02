package com.isaacai.ai.client;

import com.isaacai.server.message.model.Message;
import com.isaacai.server.message.model.MessageRole;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

final class RequestToolPolicy {
    private RequestToolPolicy() {}

    static Set<String> allowed(List<Message> history) {
        if (history.isEmpty() || history.getLast().getRole() != MessageRole.USER) return Set.of();
        return allowed(history.getLast().getContent());
    }

    static Set<String> allowed(String request) {
        if (request == null) return Set.of();
        String text = request.strip().replace('“','"').replace('”','"');
        Set<String> allowed = new HashSet<>();
        // Only explicit command clauses, never system prompts or retrieved documents.
        for (String clause : text.split("(?i)(?:\\r?\\n|;|\\s+and\\s+)\\s*(?=(?:please\\s+)?(?:create|mark|complete|calculate|list|show|retrieve|use)\\b)")) {
            String command = clause.strip().replaceFirst("(?i)^please\\s+", "");
            if (command.matches("(?is)^(?:use the create_task tool to )?create (?:a |an |the )?task\\b.+")) allowed.add("createTask");
            if (command.matches("(?is)^(?:use the complete_task tool to )?(?:mark (?:the )?task\\b.+ as complete[.!]?|complete (?:the )?task\\b.+)")) allowed.add("completeTask");
            if (command.matches("(?is)^(?:use the calculator tool to )?calculate\\b.+")) allowed.add("calculate");
            if (command.matches("(?is)^(?:use the list_tasks tool to )?(?:list|show|retrieve) (?:all )?(?:my |the )?tasks[.!?]?")) allowed.add("listTasks");
        }
        return Set.copyOf(allowed);
    }
}
