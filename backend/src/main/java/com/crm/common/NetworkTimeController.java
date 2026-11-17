package com.crm.common;

import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
public class NetworkTimeController {
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private long anchorMillis=System.currentTimeMillis();
    private long anchorNanos=System.nanoTime();
    private long nextSync;
    private boolean networkSynced;

    @GetMapping("/api/time")
    public synchronized ApiResponse<Map<String,Object>> time() {
        long now=System.nanoTime();
        if (now>=nextSync) {
            try {
                var request=HttpRequest.newBuilder(URI.create("https://www.baidu.com"))
                        .timeout(Duration.ofSeconds(3)).method("HEAD",HttpRequest.BodyPublishers.noBody()).build();
                long start=System.nanoTime();
                var response=client.send(request,HttpResponse.BodyHandlers.discarding());
                long end=System.nanoTime();
                var date=response.headers().firstValue("Date").orElseThrow();
                anchorMillis=ZonedDateTime.parse(date,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
                        +(end-start)/2_000_000;
                anchorNanos=end;
                networkSynced=true;
                nextSync=end+Duration.ofMinutes(5).toNanos();
            } catch (Exception e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                nextSync=System.nanoTime()+Duration.ofSeconds(30).toNanos();
            }
        }
        long timestamp=anchorMillis+(System.nanoTime()-anchorNanos)/1_000_000;
        return ApiResponse.ok(Map.of("timestamp",timestamp,"timeZone","Asia/Shanghai",
                "source",networkSynced ? "network" : "server"));
    }
}
