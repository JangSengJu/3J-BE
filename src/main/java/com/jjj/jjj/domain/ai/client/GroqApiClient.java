package com.jjj.jjj.domain.ai.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
// Groq API와 HTTP 통신을 수행하고 일반 응답 및 스트리밍 응답을 처리하는 클라이언트
public class GroqApiClient implements GroqClient {

    // Groq API 통신 과정에서 사용할 로거
    private static final Logger log = LoggerFactory.getLogger(GroqApiClient.class);

    // 기본 무료 모델과 재시도 횟수, 기본 허용 모델 목록
    private static final String DEFAULT_FREE_MODEL = "openai/gpt-oss-120b";
    private static final int MAX_ATTEMPTS = 3;
    private static final Set<String> DEFAULT_FREE_MODELS = Set.of(
            "openai/gpt-oss-120b",
            "openai/gpt-oss-20b",
            "qwen/qwen3.8-27b"
    );

    // API 인증, 모델, URL, 시간 제한 및 통신에 필요한 객체
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final Duration timeout;
    private final Duration deadline;
    private final Duration streamIdleTimeout;
    private final ScheduledExecutorService idleWatchdog;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    // application.yml 설정값과 ObjectMapper를 주입받아 HTTP 클라이언트 및 스트림 유휴 감시 스케줄러를 초기화한다.
    public GroqApiClient(
            @Value("${groq.api-key:}") String apiKey,
            @Value("${groq.model:" + DEFAULT_FREE_MODEL + "}") String model,
            @Value("${groq.allowed-models:}") List<String> allowedModels,
            @Value("${groq.base-url:https://api.groq.com/openai/v1}") String baseUrl,
            @Value("${groq.timeout:60s}") Duration timeout,
            @Value("${groq.deadline:30s}") Duration deadline,
            @Value("${groq.stream-idle-timeout:30s}") Duration streamIdleTimeout,
            ObjectMapper objectMapper
    ) {
        // API Key가 null이면 빈 문자열로 처리하고 앞뒤 공백 제거
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        // 허용된 무료 모델인지 검사하여 실제 사용할 모델 결정
        this.model = resolveFreeModel(model, allowedModels);
        // URL 끝의 '/'를 제거하여 경로 결합 시 중복 슬래시 방지
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        // 개별 요청, 전체 처리, 스트림 유휴 시간 제한 설정
        this.timeout = timeout;
        this.deadline = deadline;
        this.streamIdleTimeout = streamIdleTimeout;
        // JSON 직렬화 및 역직렬화에 사용할 ObjectMapper 저장
        this.objectMapper = objectMapper;
        // API 요청을 전송할 HttpClient 생성 (연결 시간 제한 10초)
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        // 스트림 유휴 시간을 감시할 단일 스레드 스케줄러 생성
        ScheduledThreadPoolExecutor watchdog = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, "groq-stream-idle-guard");
            // 애플리케이션 종료를 방해하지 않는 데몬 스레드로 설정
            thread.setDaemon(true);
            return thread;
        });
        // 취소된 작업을 스케줄러 대기열에서 제거하도록 설정
        watchdog.setRemoveOnCancelPolicy(true);
        this.idleWatchdog = watchdog;
    }

    // 설정된 모델이 허용 목록에 있는지 확인하고, 허용되지 않으면 사용할 수 있는 기본 모델로 대체한다.
    private static String resolveFreeModel(String configured, List<String> allowedModels) {
        // 설정된 허용 모델 목록을 정리하여 수정 불가능한 Set으로 변환
        // 설정된 허용 모델 목록을 정리하여 수정 불가능한 Set으로 변환
        Set<String> allowed = allowedModels == null ? Set.of() : allowedModels.stream()
                .filter(Objects::nonNull)          // null 항목 제거
                .map(String::trim)                 // 모델 이름 앞뒤 공백 제거
                .filter(value -> !value.isBlank()) // 빈 문자열 제거
                .collect(Collectors.toUnmodifiableSet());

        // 별도로 허용 목록을 지정하지 않았다면 기본 허용 모델 목록 사용
        if (allowed.isEmpty()) {
            allowed = DEFAULT_FREE_MODELS;
        }

        // 요청된 모델 이름의 앞뒤 공백 제거
        String requested = configured == null ? "" : configured.trim();
        // 요청된 모델이 허용 목록에 있으면 그대로 사용
        if (allowed.contains(requested)) {
            return requested;
        }

        // 기본 모델이 허용되면 기본 모델을, 아니면 허용 목록의 첫 모델을 대체 모델로 선택
        String fallback = allowed.contains(DEFAULT_FREE_MODEL) ? DEFAULT_FREE_MODEL : allowed.iterator().next();
        // 요청 모델이 비어 있지 않은데 허용되지 않았다면 경고 로그 출력
        if (!requested.isEmpty()) {
            log.warn("Groq model '{}' is not in the free-tier allowlist. Using '{}' instead.", requested, fallback);
        }
        return fallback;
    }

    // API Key가 설정되어 있는지 확인한다.
    @Override
    // Groq API 클라이언트의 사용 가능 여부를 반환
    public boolean isAvailable() {
        // 공백이 아닌 API Key가 존재하면 사용 가능
        return !apiKey.isBlank();
    }

    // 현재 사용하도록 결정된 모델 이름을 반환한다.
    @Override
    // 현재 설정된 Groq 모델명을 반환
    public String model() {
        return model;
    }

    // 일반 HTTP 방식으로 JSON 응답을 요청하고 결과 텍스트를 추출한다. 오류 시 조건에 따라 재시도한다.
    @Override
    // Groq API에 일반 요청을 보내고 JSON 형식의 응답을 반환
    public String generateJson(String systemInstruction, String userPrompt) throws Exception {
        // JSON 응답 모드에 맞는 요청 본문 생성
        String body = buildBody(systemInstruction, userPrompt, true);
        // 전체 요청 처리의 마감 시각을 나노초 기준으로 계산
        long deadlineNanos = System.nanoTime() + deadline.toNanos();

        GroqException lastError = null;
        // 최대 재시도 횟수만큼 요청 수행
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            // 전체 데드라인을 넘지 않도록 이번 요청의 제한 시간 계산
            Duration attemptTimeout = remainingTimeout(deadlineNanos);
            // 남은 시간이 없다면 데드라인 초과 예외 발생
            if (attemptTimeout == null) {
                // 요청의 전체 제한 시간이 초과되었음을 나타내는 예외를 생성
                throw deadlineExceeded(lastError);
            }

            // 인증 정보와 JSON 본문을 포함한 HTTP POST 요청 생성
            // SSE 응답을 요청하는 HTTP POST 요청 생성
            HttpRequest request = HttpRequest.newBuilder(endpoint("/chat/completions"))
                    .timeout(attemptTimeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response;
            try {
                // 요청을 동기 전송하고 응답 본문을 문자열로 수신
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (HttpTimeoutException e) {
                // 요청 시간이 초과되면 오류를 저장하고 재시도 가능 여부 판단
                lastError = new GroqException("Groq 요청이 시간 초과되었습니다. timeout=" + attemptTimeout, e);
                // 마지막 시도이거나 데드라인 내 재시도가 불가능하면 예외 발생
                if (attempt == MAX_ATTEMPTS || !sleepWithinDeadline(attempt, deadlineNanos)) {
                    throw lastError;
                }
                continue;
            }

            // HTTP 상태 코드가 성공(200)이 아니면 오류 응답 처리
            // 성공 상태 코드가 아니면 오류 본문을 읽고 재시도 여부 판단
            if (response.statusCode() != 200) {
                lastError = new GroqException("Groq 요청에 실패했습니다. status=" + response.statusCode()
                        + describe(response.body()));
                // 재시도 불가 상태이거나 마지막 시도 또는 대기 시간 부족이면 예외 발생
                if (!isRetryable(response.statusCode()) || attempt == MAX_ATTEMPTS
                        || !sleepWithinDeadline(attempt, deadlineNanos)) {
                    throw lastError;
                }
                continue;
            }

            // 응답 JSON을 파싱하고 생성된 텍스트 추출
            String text = extractText(objectMapper.readTree(response.body()));
            // 추출한 텍스트가 비어 있으면 오류 처리
            if (text.isBlank()) {
                throw new GroqException("Groq 응답이 비어 있습니다.");
            }
            return text;
        }
        throw lastError;
    }

    // SSE 스트리밍 요청을 보내고 수신한 텍스트 조각을 onDelta 콜백으로 전달한다.
    @Override
    // Groq API의 스트리밍 응답을 수신해 새로 도착한 텍스트를 콜백으로 전달
    public void streamMarkdown(String systemInstruction, String userPrompt, Consumer<String> onDelta) throws Exception {
        // 스트리밍 응답 모드에 맞는 요청 본문 생성
        String body = buildBody(systemInstruction, userPrompt, false);

        GroqException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(endpoint("/chat/completions"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Accept", "text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            // 응답 본문을 InputStream으로 받아 스트리밍 처리
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                String error;
                try (InputStream input = response.body();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                    // 오류 응답을 최대 20줄까지 읽어 하나의 문자열로 결합
                    error = reader.lines().limit(20).collect(Collectors.joining("\n"));
                }
                lastError = new GroqException("Groq 스트리밍 요청에 실패했습니다. status=" + response.statusCode()
                        + describe(error));
                // 재시도 불가 상태이거나 마지막 시도이면 예외 발생
                if (!isRetryable(response.statusCode()) || attempt == MAX_ATTEMPTS) {
                    throw lastError;
                }
                // 다음 요청 전 재시도 대기
                backoff(attempt);
                continue;
            }

            try (InputStream input = response.body();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                // 일정 시간 동안 데이터가 없으면 스트림을 닫도록 감시 예약
                ScheduledFuture<?> idleGuard = scheduleIdleGuard(input);
                try {
                    String line;
                    // SSE 스트림을 한 줄씩 읽고 연결 종료 시 반복 종료
                    while ((line = reader.readLine()) != null) {
                        // 데이터 수신 시 유휴 감시 시간을 다시 설정
                        idleGuard = renewIdleGuard(idleGuard, input);
                        // data: 로 시작하지 않는 SSE 줄은 처리하지 않음
                        if (!line.startsWith("data:")) {
                            continue;
                        }
                        // SSE 접두사를 제거하고 실제 데이터 추출
                        String data = line.substring("data:".length()).trim();
                        // 빈 데이터 또는 스트림 종료 표시는 건너뜀
                        if (data.isEmpty() || "[DONE]".equals(data)) {
                            continue;
                        }

                        // 수신한 JSON에서 이번 응답 조각(delta) 추출
                        String delta = extractDelta(objectMapper.readTree(data));
                        // 실제 텍스트가 있을 때만 호출자에게 전달
                        if (!delta.isEmpty()) {
                            onDelta.accept(delta);
                        }
                    }
                } finally {
                    // 스트림 처리가 끝나면 유휴 감시 작업 취소
                    idleGuard.cancel(false);
                    // InputStream 종료
                    closeQuietly(input);
                }
            }
            return;
        }
        throw lastError;
    }

    // 지정된 유휴 시간이 지나면 InputStream을 닫는 작업을 예약한다.
    private ScheduledFuture<?> scheduleIdleGuard(InputStream input) {
        return idleWatchdog.schedule(() -> closeQuietly(input), streamIdleTimeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    // 기존 유휴 감시 작업을 취소하고 새로운 감시 작업을 예약한다.
    private ScheduledFuture<?> renewIdleGuard(ScheduledFuture<?> previous, InputStream input) {
        // 이전에 예약된 종료 작업 취소
        previous.cancel(false);
        // 스트림에서 일정 시간 동안 데이터가 도착하지 않을 때를 감지하도록 작업을 예약
        return scheduleIdleGuard(input);
    }

    // InputStream을 닫으며, 종료 과정의 IOException은 무시한다.
    private static void closeQuietly(InputStream input) {
        try {
            input.close();
        } catch (IOException ignored) {
            // stream already closed
        }
    }

    // HTTP 상태 코드가 재시도 가능한 오류인지 판별한다.
    private static boolean isRetryable(int statusCode) {
        return statusCode == 429 || statusCode == 500 || statusCode == 502 || statusCode == 503 || statusCode == 504;
    }

    // 전체 데드라인과 개별 timeout을 비교해 이번 요청의 남은 제한 시간을 계산한다.
    private Duration remainingTimeout(long deadlineNanos) {
        // 현재 시각을 기준으로 데드라인까지 남은 나노초 계산
        long remainingNanos = deadlineNanos - System.nanoTime();
        // 남은 시간이 없거나 초과했다면 null 반환
        if (remainingNanos <= 0) {
            return null;
        }
        // 남은 시간을 Duration으로 변환
        Duration remaining = Duration.ofNanos(remainingNanos);
        return timeout.compareTo(remaining) > 0 ? remaining : timeout;
    }

    // 재시도 대기 시간이 데드라인을 넘지 않을 때만 대기하고 true를 반환한다.
    private boolean sleepWithinDeadline(int attempt, long deadlineNanos) throws InterruptedException {
        // 시도 횟수에 비례해 대기 시간 계산 (500ms * 시도 횟수)
        long backoffMillis = 500L * attempt;
        // 대기 후 데드라인에 도달하거나 초과한다면 재시도하지 않음
        if (System.nanoTime() + backoffMillis * 1_000_000L >= deadlineNanos) {
            return false;
        }
        Thread.sleep(backoffMillis);
        return true;
    }

    // 전체 처리 제한 시간 초과 시 발생시킬 예외를 생성한다.
    private GroqException deadlineExceeded(GroqException lastError) {
        return new GroqException("Groq 요청이 데드라인(" + deadline + ")을 초과했습니다."
                + (lastError == null ? "" : " 마지막 오류: " + lastError.getMessage()));
    }

    // 오류 응답 문자열을 정리하고 최대 300자로 제한한다.
    private static String describe(String body) {
        // 오류 본문이 없으면 빈 문자열 반환
        if (body == null || body.isBlank()) {
            // 문자열 content가 아니면 추출할 텍스트가 없으므로 빈 문자열 반환
            return "";
        }
        // 앞뒤 공백 제거
        String trimmed = body.trim();
        return trimmed.length() > 300 ? trimmed.substring(0, 300) : trimmed;
    }

    // 재시도 횟수에 비례하여 대기한다.
    private static void backoff(int attempt) throws InterruptedException {
        Thread.sleep(500L * attempt);
    }

    // Base URL과 API 경로를 결합하여 URI를 생성한다.
    private URI endpoint(String path) {
        return URI.create(baseUrl + path);
    }

    // 모델 설정과 메시지를 포함한 Groq API 요청 JSON 본문을 생성한다.
    private String buildBody(String systemInstruction, String userPrompt, boolean json) throws Exception {
        // 요청 옵션을 저장할 Map 생성
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", json ? 0.2 : 0.4);
        body.put("max_tokens", 8192);
        // JSON 모드가 아니면 스트리밍 활성화
        body.put("stream", !json);
        // JSON 응답을 요청하는 경우 응답 형식을 JSON Object로 지정
        if (json) {
            body.put("response_format", Map.of("type", "json_object"));
        }

        // system 및 user 메시지를 담을 목록 생성
        List<Map<String, String>> messages = new ArrayList<>();
        // 시스템 지침이 존재할 때만 system 역할 메시지 추가
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemInstruction));
        }
        // 사용자 프롬프트 추가 (null이면 빈 문자열 사용)
        messages.add(Map.of("role", "user", "content", userPrompt == null ? "" : userPrompt));
        // 메시지 목록을 요청 본문에 포함
        body.put("messages", messages);

        // Map을 JSON 문자열로 직렬화하여 반환
        return objectMapper.writeValueAsString(body);
    }

    // 일반 API 응답의 choices[0].message.content에서 텍스트를 추출한다.
    private String extractText(JsonNode root) {
        // JSON 응답에서 choices[0].message 경로 접근
        JsonNode message = root == null ? null : root.path("choices").path(0).path("message");
        // message 내부의 content 필드 추출
        JsonNode content = message.path("content");
        // content가 문자열이면 그대로 반환
        // content가 문자열인 경우 텍스트 조각 반환
        if (content.isTextual()) {
            return content.asString();
        }
        // content가 배열이면 각 요소의 text를 이어 붙임
        if (content.isArray()) {
            StringBuilder text = new StringBuilder();
            // 배열의 각 요소를 순회
            for (JsonNode part : content) {
                // 현재 요소에서 text 필드 추출
                JsonNode value = part.get("text");
                // text 필드가 존재하고 문자열인 경우에만 누적
                if (value != null && value.isTextual()) {
                    text.append(value.asString());
                }
            }
            return text.toString();
        }
        throw new GroqException("Groq 응답에 텍스트가 없습니다.");
    }

    // 스트리밍 응답의 choices[0].delta.content에서 텍스트 조각을 추출한다.
    private String extractDelta(JsonNode root) {
        // JSON 응답에서 choices[0].delta 경로 접근
        JsonNode delta = root == null ? null : root.path("choices").path(0).path("delta");
        // delta 내부의 content 필드 추출
        JsonNode content = delta.path("content");
        if (content.isTextual()) {
            return content.asString();
        }
        return "";
    }
}
