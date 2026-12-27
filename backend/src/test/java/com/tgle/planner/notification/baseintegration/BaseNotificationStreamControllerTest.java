package com.tgle.planner.notification.baseintegration;

import com.tgle.planner.ApiPaths;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

public class BaseNotificationStreamControllerTest extends BaseNotificationControllerTest {

    protected RestTestClient.ResponseSpec stream() {
        return stream((String) null);
    }

    protected RestTestClient.ResponseSpec stream(Long lastEventId) {
        return stream(lastEventId != null ? String.valueOf(lastEventId) : null);
    }

    protected RestTestClient.ResponseSpec stream(String lastEventId) {
        return restTestClient.get()
                .uri(ApiPaths.NOTIFICATIONS + "/stream")
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setAccept(List.of(MediaType.TEXT_EVENT_STREAM));
                    if (lastEventId != null) {
                        httpHeaders.set("Last-Event-ID", lastEventId);
                    }
                })
                .exchange();
    }
}
