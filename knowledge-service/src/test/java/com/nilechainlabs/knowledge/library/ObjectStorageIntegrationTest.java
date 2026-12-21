package com.nilechainlabs.knowledge.library;

import static org.assertj.core.api.Assertions.assertThat;

import com.nilechainlabs.knowledge.library.service.LibraryObjectStore;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitAllStrategy;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/** Verifies the actual S3 provider and SDK wire/checksum interoperability, including retries. */
@Testcontainers(disabledWithoutDocker = true)
class ObjectStorageIntegrationTest {
  @Container
  static GenericContainer<?> storage = new GenericContainer<>(DockerImageName.parse(
      "chrislusf/seaweedfs@sha256:4e61d15fd35994cb1e43e1e553dff106794841fd9a99ade2fc8c8bfce4d7872d"))
      .withEnv("AWS_ACCESS_KEY_ID", "test-object-key")
      .withEnv("AWS_SECRET_ACCESS_KEY", "test-only-object-secret")
      .withEnv("S3_BUCKET", "education-library")
      .withCommand("mini", "-dir=/data", "-ip=127.0.0.1")
      .withExposedPorts(8333, 9333)
      .waitingFor(new WaitAllStrategy()
          .withStrategy(Wait.forHttp("/cluster/status").forPort(9333))
          .withStrategy(Wait.forHttp("/").forPort(8333).forStatusCode(403)));

  @Test
  void checksumProtectedUploadsReadBackExactlyAcrossChunkBoundariesAndRepeatedWrites() {
    try (var store = new LibraryObjectStore("http://" + storage.getHost() + ":"
        + storage.getMappedPort(8333), "test-object-key", "test-only-object-secret",
        "education-library")) {
      for (int length : new int[] {511, 512, 513, 2048}) {
        byte[] content = "a".repeat(length).getBytes(StandardCharsets.UTF_8);
        String key = "verification/" + length + ".txt";
        store.putStarter(key, content);
        assertThat(store.read(key)).containsExactly(content);
        store.putStarter(key, content);
        assertThat(store.read(key)).containsExactly(content);
      }
    }
  }
}
