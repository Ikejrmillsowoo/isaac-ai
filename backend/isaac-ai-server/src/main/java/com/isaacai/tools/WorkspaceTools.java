package com.isaacai.tools;

import java.util.UUID;
import java.util.List;
import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class WorkspaceTools {
    private final java.util.List<String> proposals = new java.util.ArrayList<>();
    public String pendingSummary() { return String.join("\n", proposals); }
    private final UUID workspace;
    private final TaskActions actions;
    public WorkspaceTools(UUID workspace, TaskActions actions) {
        this.workspace=workspace; this.actions=actions;
    }
    @Tool(description="Calculate two decimal numbers with +, -, * or /.")
    public String calculate(String left,String operator,String right) {
        actions.requireEnabled(workspace);
        try { String result=ToolCalculator.calculate(left,operator,right); actions.auditRead(workspace,"calculate",left+" "+operator+" "+right,result); return result; }
        catch (IllegalArgumentException | ArithmeticException e) { return "Invalid calculation"; }
    }
    @Tool(description="List tasks in the current workspace, including their IDs.")
    public List<Map<String,Object>> listTasks() { actions.requireEnabled(workspace); var tasks=actions.tasks(workspace); actions.auditRead(workspace,"list_tasks","List tasks","Returned "+tasks.size()+" tasks"); return tasks; }
    @Tool(description="Propose creating a task. Does not create it until the user approves in the Actions panel.")
    public String createTask(@ToolParam(description="Task title, maximum 300 characters") String title) {
        String result = "Task creation proposed: " + title + ". Pending your approval in the Actions panel. Action ID: " + actions.propose(workspace,"create_task",title);
        proposals.add(result);
        return result;
    }
    @Tool(description="Propose marking an existing task complete. Requires user approval in the Actions panel.")
    public String completeTask(@ToolParam(description="Exact task title or existing task UUID") String taskId) {
        String result = "Task completion proposed: " + taskId + ". Pending your approval in the Actions panel. Action ID: " + actions.propose(workspace,"complete_task",taskId);
        proposals.add(result);
        return result;
    }
}
