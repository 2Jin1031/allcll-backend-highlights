package kr.allcll.backend.domain.user;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import kr.allcll.backend.client.ConnectionEventListener;
import kr.allcll.backend.client.ConnectionHeaderInterceptor;
import kr.allcll.backend.client.LoginProperties;
import kr.allcll.backend.domain.user.dto.LoginRequest;
import kr.allcll.backend.support.exception.AllcllErrorCode;
import kr.allcll.backend.support.exception.AllcllException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.FormBody;
import okhttp3.JavaNetCookieJar;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Pattern RESULT_PATTERN = Pattern.compile("var result = '(\\w+)'");
    private final LoginProperties properties;
    private final OkHttpClient loginHttpClient;

    public OkHttpClient login(LoginRequest loginRequest) {
        String studentId = loginRequest.studentId();
        try {
            String password = loginRequest.password();

            CookieManager cookieManager = new CookieManager();
            cookieManager.setCookiePolicy(CookiePolicy.ACCEPT_ALL);

            OkHttpClient client = loginHttpClient.newBuilder()
                .cookieJar(new JavaNetCookieJar(cookieManager))
                .eventListener(new ConnectionEventListener())
                .addNetworkInterceptor(new ConnectionHeaderInterceptor())
                .build();

            RequestBody body = new FormBody.Builder()
                .add("id", studentId)
                .add("password", password)
                .add("rtUrl", properties.portalLoginRedirectUrl())
                .build();

            Request request = new Request.Builder()
                .url(properties.portalLoginUrl())
                .post(body)
                .header("Referer", properties.portalLoginReferer())
                .build();

            try (Response response = client.newCall(request).execute()) {
                validateLoginResponse(studentId, response);
                log.info("[Login] 로그인 성공 (학번: {})", studentId);
                return client;
            }
        } catch (IOException exception) {
            log.error("[Login] 세종포털 통신 오류 (학번: {})", studentId, exception);
            throw new AllcllException(AllcllErrorCode.SEJONG_LOGIN_IO_ERROR, exception);
        }
    }

    private void validateLoginResponse(String studentId, Response response) throws IOException {
        if (!response.isSuccessful()) {
            log.warn("[Login] 로그인 실패 (학번: {}, 응답코드: {})", studentId, response.code());
            throw new AllcllException(AllcllErrorCode.SEJONG_LOGIN_FAIL);
        }
        // 세종대 포털은 로그인 실패에도 200을 반환하므로 응답 본문의 var result 값으로 판단
        String responseBody = response.body() != null ? response.body().string() : "";
        String resultCode = parseResultCode(responseBody);
        if ("OK".equals(resultCode)) {
            return;
        }
        throw classifyLoginFailure(studentId, resultCode, responseBody);
    }

    private String parseResultCode(String responseBody) {
        Matcher matcher = RESULT_PATTERN.matcher(responseBody);
        if (matcher.find()) {
            return matcher.group(1);
        }
        if (responseBody.contains("개인정보 수집동의")) {
            return "privacyConsent";
        }
        return "";
    }

    private AllcllException classifyLoginFailure(String studentId, String resultCode, String responseBody) {
        return switch (resultCode) {
            case "erridpwd", "Error" -> new AllcllException(AllcllErrorCode.SEJONG_LOGIN_FAIL);
            case "pwdNeedChg" -> new AllcllException(AllcllErrorCode.SEJONG_PASSWORD_CHANGE_REQUIRED);
            case "invalid" -> new AllcllException(AllcllErrorCode.SEJONG_ACCOUNT_LOCKED);
            case "privacyConsent" -> new AllcllException(AllcllErrorCode.SEJONG_PRIVACY_CONSENT_REQUIRED);
            default -> {
                log.warn("[Login] 로그인 실패 - 미분류 (학번: {}, resultCode: {}, body: {})",
                    studentId, resultCode, responseBody);
                yield new AllcllException(AllcllErrorCode.SEJONG_LOGIN_FAIL);
            }
        };
    }
}
