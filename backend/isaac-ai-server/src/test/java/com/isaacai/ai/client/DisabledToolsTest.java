package com.isaacai.ai.client;

import com.isaacai.ai.mapper.AiMessageMapper;
import com.isaacai.server.message.model.Message;
import com.isaacai.server.message.model.MessageRole;
import com.isaacai.tools.TaskActions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import java.util.List;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class DisabledToolsTest {
    @Test void disabledRequestsNeverReachModel() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient model = mock(ChatClient.class);
        when(builder.build()).thenReturn(model);
        TaskActions actions = mock(TaskActions.class);
        AiMessageMapper mapper = mock(AiMessageMapper.class);
        Message message = mock(Message.class);
        when(message.getRole()).thenReturn(MessageRole.USER);
        when(message.getContent()).thenReturn("Create a task titled \"Review\".");
        var history = List.of(message);
        UUID workspace = UUID.randomUUID();
        var sync = new OllamaAiChatClient(builder, mapper, actions);
        var streaming = new OllamaAiStreamingClient(builder, mapper, sync, actions);
        String expected = "Tools are disabled in this workspace. No action was performed or proposed.";
        assertEquals(expected, sync.chatWithTools("system", history, workspace));
        reactor.test.StepVerifier.create(streaming.streamWithTools("system", history, workspace))
            .expectNext(expected).verifyComplete();
        verifyNoInteractions(model);
        verify(actions, times(2)).enabled(workspace);
        verifyNoMoreInteractions(actions);
    }
}
