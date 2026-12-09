package io.getstream;

import io.getstream.exceptions.StreamException;
import io.getstream.models.*;
import io.getstream.services.Chat;
import io.getstream.services.Video;
import io.getstream.services.framework.StreamSDKClient;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.apache.commons.lang3.RandomStringUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;

// Inherited by every subclass: the @BeforeAll below creates users, a channel and a
// message on a live Stream app, so anything extending this is an integration test.
@Tag("integration")
public class BasicTest {
  static StreamSDKClient client;

  protected static FullUserResponse testUser;
  protected static List<FullUserResponse> testUsers = new ArrayList<>();
  protected static ChannelStateResponse testChannelGetResponse;
  protected static ChannelResponse testChannel;
  protected static MessageResponse testMessage;
  static Chat chat;
  static Video video;

  @BeforeAll
  static void setup() throws Exception {
    client = new StreamSDKClient();

    chat = client.chat();
    video = client.video();

    setProperties();
    //    cleanChannels();
    //    cleanChannelTypes();
    //    cleanBlocklists();
    //    cleanCommands();
    upsertUsers();
    createTestChannel();
    createTestMessage();
    pause();
  }

  private static void cleanChannels() throws StreamException, NullPointerException {
    while (true) {
      List<String> channels =
          chat
              .queryChannels(QueryChannelsRequest.builder().build())
              .execute()
              .getData()
              .getChannels()
              .stream()
              .map(channel -> channel.getChannel().getCid())
              .collect(Collectors.toList());

      if (channels.isEmpty()) {
        break;
      }

      var deleteManyResponse =
          chat.deleteChannels(
                  DeleteChannelsRequest.builder().cids(channels).hardDelete(true).build())
              .execute();
      String taskId = deleteManyResponse.getData().getTaskID();
      Assertions.assertNotNull(taskId);

      System.out.printf("Waiting for channel deletion task %s to complete...\n", taskId);

      while (true) {
        var response = client.getTask(taskId).execute();
        String status = response.getData().getStatus();

        if (status.equals("completed") || status.equals("ok")) {
          break;
        }
        if (status.equals("failed") || status.equals("error")) {
          throw new StreamException(
              String.format(
                  "Failed to delete channel(task_id: %s): %s",
                  response.getData().getTaskID(), status),
              (Throwable) null);
        }

        // wait for the channels to delete
        Assertions.assertDoesNotThrow(() -> Thread.sleep(500));
      }
    }
  }

  private static void cleanChannelTypes() throws Exception {
    chat.listChannelTypes()
        .execute()
        .getData()
        .getChannelTypes()
        .values()
        .forEach(
            channelType -> {
              try {
                chat.deleteChannelType(channelType.getName()).execute();
              } catch (Exception e) {
                // Do nothing. Happens when there are channels of that type
              }
            });
  }

  private static void cleanBlocklists() throws Exception {
    client
        .listBlockLists()
        .execute()
        .getData()
        .getBlocklists()
        .forEach(
            blocklist -> {
              try {
                client.deleteBlockList(blocklist.getName()).execute();
              } catch (Exception e) {
                // Do nothing this happens for built in
              }
            });
  }

  private static void cleanCommands() throws Exception {
    chat.listCommands()
        .execute()
        .getData()
        .getCommands()
        .forEach(
            command -> {
              try {
                chat.deleteCommand(command.getName()).execute();
              } catch (Exception e) {
                // Do nothing
              }
            });

    waitFor(
        () -> {
          var commands =
              Assertions.assertDoesNotThrow(
                  () -> chat.listCommands().execute().getData().getCommands());
          return commands.size() == 5; // Built-in 5 commands
        });
  }

  private static void createTestMessage() throws Exception {
    testMessage = sendTestMessage();
  }

  private static void createTestChannel() throws Exception {
    testChannelGetResponse = createRandomChannel();
    testChannel = testChannelGetResponse.getChannel();
  }

  static void upsertUsers() throws Exception {
    String id1 = RandomStringUtils.randomAlphabetic(10);
    String id2 = RandomStringUtils.randomAlphabetic(10);
    String id3 = RandomStringUtils.randomAlphabetic(10);
    String id4 = RandomStringUtils.randomAlphabetic(10);

    UserRequest testUserRequestObject =
        UserRequest.builder().id(id1).name("Gandalf " + id1).build();

    List<UserRequest> testUsersRequestObjects = new ArrayList<>();

    testUsersRequestObjects.add(testUserRequestObject);
    testUsersRequestObjects.add(UserRequest.builder().id(id2).name("Frodo " + id2).build());
    testUsersRequestObjects.add(UserRequest.builder().id(id3).name("Hobbit " + id3).build());
    testUsersRequestObjects.add(UserRequest.builder().id(id4).name("Samwise " + id4).build());

    UpdateUsersRequest updateUsersRequest =
        UpdateUsersRequest.builder()
            .users(
                testUsersRequestObjects.stream()
                    .collect(Collectors.toMap(UserRequest::getId, x -> x)))
            .build();

    testUsers =
        client.updateUsers(updateUsersRequest).execute().getData().getUsers().values().stream()
            .toList();
    testUser = testUsers.get(0);
  }

  @AfterAll
  static void deleteTestUsers() {
    deleteUsersWithRetry(testUsers.stream().map(FullUserResponse::getId).toList());
  }

  /**
   * Hard-deletes users with retry on rate-limit errors. Retries up to 10 times with exponential
   * backoff (3s, 6s, 9s...).
   */
  protected static void deleteUsersWithRetry(List<String> userIds) {
    for (int i = 0; i < 10; i++) {
      try {
        client
            .deleteUsers(
                DeleteUsersRequest.builder()
                    .userIds(userIds)
                    .user("hard")
                    .messages("hard")
                    .conversations("hard")
                    .build())
            .execute();
        return;
      } catch (Exception e) {
        String msg = e.getMessage();
        if (msg == null || !msg.contains("Too many requests")) return;
        try {
          Thread.sleep((long) (i + 1) * 3000L);
        } catch (InterruptedException ignored) {
        }
      }
    }
  }

  static void setProperties() {
    System.setProperty(
        "java.util.logging.SimpleFormatter.format",
        "%1$tY-%1$tm-%1$td %1$tH:%1$tM:%1$tS %4$s %2$s %5$s%6$s%n");
  }

  protected static List<ChannelMemberRequest> buildChannelMembersList() {
    return testUsers.stream()
        .map(user -> ChannelMemberRequest.builder().userID(user.getId()).build())
        .collect(Collectors.toList());
  }

  protected static ChannelStateResponse createRandomChannel() throws Exception {
    return chat.getOrCreateChannel(
            "team",
            RandomStringUtils.randomAlphabetic(12),
            GetOrCreateChannelRequest.builder()
                .data(
                    ChannelInput.builder()
                        .createdBy(UserRequest.builder().id(testUser.getId()).build())
                        .members(buildChannelMembersList())
                        .build())
                .build())
        .execute()
        .getData();
  }

  protected static MessageResponse sendTestMessage() throws Exception {
    String text = UUID.randomUUID().toString();
    MessageRequest messageRequest =
        MessageRequest.builder().text(text).userID(testUser.getId()).build();
    return chat.sendMessage(
            testChannel.getType(),
            testChannel.getId(),
            SendMessageRequest.builder().message(messageRequest).build())
        .execute()
        .getData()
        .getMessage();
  }

  /**
   * This is used to pause after creation, as there can be a small delay before we can act upon the
   * resource
   */
  protected static void pause() {
    try {
      java.lang.Thread.sleep(6000);
    } catch (InterruptedException e) {
      // Do nothing
    }
  }

  protected static void waitFor(Supplier<Boolean> predicate) {
    waitFor(predicate, 500L, 15000L);
  }

  protected static void waitFor(Supplier<Boolean> predicate, Long askInterval, Long timeout) {
    var start = System.currentTimeMillis();

    while (true) {
      if (timeout < (System.currentTimeMillis() - start)) {
        Assertions.fail(new TimeoutException());
      }

      if (Assertions.assertDoesNotThrow(predicate::get)) {
        return;
      }

      Assertions.assertDoesNotThrow(() -> java.lang.Thread.sleep(askInterval));
    }
  }

  /**
   * Polls the given task ID until it reaches "completed" or "failed" status. Polls up to 30 times
   * with 1-second intervals.
   */
  protected static void waitForAsyncTask(String taskId) throws Exception {
    for (int i = 0; i < 30; i++) {
      var result = client.getTask(taskId).execute();
      String status = result.getData().getStatus();
      if ("completed".equals(status) || "failed".equals(status)) return;
      Thread.sleep(1000);
    }
    Assertions.fail("Task " + taskId + " did not complete after 30 attempts");
  }
}
