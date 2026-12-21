package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.library.exception.BusinessException;
import java.net.URI;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/** Private object access; only server-owned keys reach the configured storage endpoint. */
@Component
public class LibraryObjectStore implements AutoCloseable {
  public static final int MAX_CONTENT_BYTES = 2 * 1024 * 1024;
  private final S3Client s3;
  private final String bucket;

  /** Configures private server credentials and bounded network timeouts. */
  public LibraryObjectStore(@Value("${object-storage.endpoint:http://localhost:8333}") String endpoint,
      @Value("${object-storage.access-key:unconfigured}") String key,
      @Value("${object-storage.secret-key:unconfigured}") String secret,
      @Value("${object-storage.bucket:education-library}") String bucket) {
    this.bucket = bucket;
    this.s3 = S3Client.builder().endpointOverride(URI.create(endpoint)).region(Region.US_EAST_1)
        .serviceConfiguration(config -> config.chunkedEncodingEnabled(false))
        .forcePathStyle(true).credentialsProvider(StaticCredentialsProvider.create(
            AwsBasicCredentials.create(key, secret)))
        .httpClientBuilder(UrlConnectionHttpClient.builder()
            .connectionTimeout(Duration.ofSeconds(5))
            .socketTimeout(Duration.ofSeconds(15))).build();
  }

  /** Reads at most the supported reader limit and hides storage internals on failure. */
  public byte[] read(String key) {
    try (var stream = s3.getObject(request -> request.bucket(bucket).key(key))) {
      byte[] bytes = stream.readNBytes(MAX_CONTENT_BYTES + 1);
      if (bytes.length > MAX_CONTENT_BYTES) {
        throw new IllegalStateException("Reader size limit exceeded");
      }
      return bytes;
    } catch (Exception exception) {
      // Never return credentials, signed requests or storage internals in an API error.
      throw new BusinessException("Resource content is temporarily unavailable.",
          HttpStatus.SERVICE_UNAVAILABLE, "CONTENT_UNAVAILABLE");
    }
  }

  /** Installs immutable development fixture bytes under their content-addressed key. */
  public void putStarter(String key, byte[] bytes) {
    if (bytes.length > MAX_CONTENT_BYTES) {
      throw new IllegalArgumentException("Starter file exceeds reader size limit");
    }
    s3.putObject(request -> request.bucket(bucket).key(key)
        .contentType("text/plain; charset=utf-8")
        .checksumSHA256(Base64.getEncoder().encodeToString(
            HexFormat.of().parseHex(ResourceContentService.sha256(bytes)))),
        RequestBody.fromBytes(bytes));
  }

  @Override
  public void close() {
    s3.close();
  }
}
