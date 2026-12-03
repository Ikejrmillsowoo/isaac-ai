package com.isaacai.tools;

import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TaskActionsIntegrationTest {
 @Autowired TaskActions actions;
 @Autowired JdbcTemplate jdbc;
 UUID a,b;
 @BeforeEach void setup() {
  a=UUID.randomUUID(); b=UUID.randomUUID();
  for(UUID id: new UUID[]{a,b}) jdbc.update("INSERT INTO workspaces(id,name,created_at,updated_at) VALUES (?,?,now(),now())",id,id.toString());
 }
 @AfterEach void cleanup() { jdbc.update("DELETE FROM workspaces WHERE id IN (?,?)",a,b); }
 @Test void approvalAndIsolation() {
  assertFalse(actions.enabled(a));
  assertThrows(ResponseStatusException.class,()->actions.propose(a,"create_task","Review"));
  actions.setEnabled(a,true); actions.setEnabled(b,true);
  UUID id=actions.propose(a,"create_task","Review");
  assertTrue(actions.tasks(a).isEmpty());
  assertTrue(actions.history(b).isEmpty());
  assertThrows(ResponseStatusException.class,()->actions.decide(b,id,true));
  actions.decide(a,id,true);
  assertEquals(1,actions.tasks(a).size());
  assertTrue(actions.tasks(b).isEmpty());
  assertThrows(ResponseStatusException.class,()->actions.decide(a,id,true));
  assertEquals(1,actions.tasks(a).size());
  String task=actions.tasks(a).getFirst().get("id").toString();
  assertThrows(ResponseStatusException.class,()->actions.propose(b,"complete_task",task));
  UUID completion=actions.propose(a,"complete_task",task);
  actions.decide(a,completion,true);
  assertEquals(true,actions.tasks(a).getFirst().get("completed"));
 }
 @Test void titleResolutionAndPendingSummary() {
  actions.setEnabled(a,true); actions.setEnabled(b,true);
  actions.decide(a,actions.propose(a,"create_task","Review"),true);
  assertThrows(ResponseStatusException.class,()->actions.propose(b,"complete_task","Review"));
  WorkspaceTools tools = new WorkspaceTools(a,actions);
  tools.completeTask("review");
  assertTrue(tools.pendingSummary().contains("Pending your approval"));
  assertEquals(false,actions.tasks(a).getFirst().get("completed"));
  var pending=actions.history(a).getFirst();
  assertEquals("PENDING",pending.get("status"));
  actions.decide(a,(UUID)pending.get("id"),true);
  assertEquals(true,actions.tasks(a).getFirst().get("completed"));
  actions.decide(a,actions.propose(a,"create_task","Review"),true);
  assertThrows(ResponseStatusException.class,()->actions.propose(a,"complete_task","Review"));
 }
 @Test void concurrentApprovalExecutesOnlyOnce() throws Exception {
  actions.setEnabled(a,true);
  UUID id=actions.propose(a,"create_task","Concurrent");
  var ready=new java.util.concurrent.CountDownLatch(2);
  var start=new java.util.concurrent.CountDownLatch(1);
  java.util.concurrent.Callable<Boolean> approve=()->{
   ready.countDown();
   if(!start.await(5,java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout");
   try { actions.decide(a,id,true); return true; }
   catch(ResponseStatusException e) { assertEquals(409,e.getStatusCode().value()); return false; }
  };
  try(var pool=java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
   var first=pool.submit(approve); var second=pool.submit(approve);
   assertTrue(ready.await(5,java.util.concurrent.TimeUnit.SECONDS));
   start.countDown();
   assertNotEquals(first.get(10,java.util.concurrent.TimeUnit.SECONDS),second.get(10,java.util.concurrent.TimeUnit.SECONDS));
  }
  assertEquals(1,actions.tasks(a).size());
 }
 @Test void rejectionAndRevocation() {
  actions.setEnabled(a,true);
  UUID id=actions.propose(a,"create_task","Rejected");
  actions.setEnabled(a,false);
  assertThrows(ResponseStatusException.class,()->actions.decide(a,id,true));
  actions.decide(a,id,false);
  assertTrue(actions.tasks(a).isEmpty());
  assertEquals("REJECTED",actions.history(a).getFirst().get("status"));
 }
}
