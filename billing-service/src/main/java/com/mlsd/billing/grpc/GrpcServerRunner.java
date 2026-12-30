package com.mlsd.billing.grpc;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import io.grpc.Server;
import io.grpc.ServerBuilder;

@Component
public class GrpcServerRunner implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(GrpcServerRunner.class);

    private final BillingGrpcService billingGrpcService;
    private final int configuredPort;
    private Server server;
    private volatile boolean running = false;

    public GrpcServerRunner(
            BillingGrpcService billingGrpcService,
            @Value("${grpc.server.port:9090}") int configuredPort) {
        this.billingGrpcService = billingGrpcService;
        this.configuredPort = configuredPort;
    }

    @Override
    public void start() {
        if (configuredPort < 0 || running) {
            return;
        }
        try {
            server = ServerBuilder.forPort(configuredPort)
                    .addService(billingGrpcService)
                    .build()
                    .start();
            running = true;
            log.info("gRPC server started on port {}", server.getPort());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start gRPC server on port " + configuredPort, e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
            server.shutdown();
            try {
                if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                    server.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                server.shutdownNow();
            }
            server = null;
        }
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    // Start before Tomcat so gRPC is ready when HTTP probes pass
    @Override
    public int getPhase() {
        return 0;
    }

    public int getPort() {
        return server != null ? server.getPort() : configuredPort;
    }
}
