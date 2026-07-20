package rpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.stub.StreamObserver;

import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class SensorServer {
    private static final Logger logger = Logger.getLogger(SensorServer.class.getName());
    private final int port;
    private final Server server;

    public SensorServer(int port) {
        this.port = port;
        this.server = ServerBuilder
                .forPort(port)
                .addService(new SensorServiceImpl())
                .build();
    }

    public void start() throws IOException {
        server.start();
        logger.info("gRPC-Server started on port " + port);
    }

    public void stop() {
        if (server != null) {
            server.shutdown();
        }
    }

    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) throws Exception {
        SensorServer server = new SensorServer(9090);
        server.start();
        server.blockUntilShutdown();
    }

    // Service-Implementierung
    private static class SensorServiceImpl extends rpc.SensorServiceGrpc.SensorServiceImplBase {
        private static final Logger logger = Logger.getLogger(SensorServiceImpl.class.getName());
        private final SensorStorage storage = new SensorStorage();

        @Override
        public void sendSensorData(rpc.SensorServiceOuterClass.SensorUpdateRequest request,
                                   StreamObserver<rpc.SensorServiceOuterClass.SensorUpdateResponse> responseObserver) {
            try {
                // ===== KONVERTIERUNG: Proto → common.SensorData =====
                List<common.SensorData> converted = request.getDataList().stream()
                        .map(proto -> new common.SensorData(
                                proto.getSensorId(),
                                proto.getType(),
                                proto.getValue(),
                                proto.getUnit()
                        ))
                        .collect(Collectors.toList());

                storage.save(converted);
                int count = converted.size();
                logger.info("Received " + count + " sensor data entries");

                rpc.SensorServiceOuterClass.SensorUpdateResponse response =
                        rpc.SensorServiceOuterClass.SensorUpdateResponse.newBuilder()
                                .setSuccess(true)
                                .setMessage("Daten gespeichert")
                                .setReceivedCount(count)
                                .build();

                responseObserver.onNext(response);
                responseObserver.onCompleted();

            } catch (Exception e) {
                logger.severe("Fehler beim Speichern: " + e.getMessage());
                rpc.SensorServiceOuterClass.SensorUpdateResponse response =
                        rpc.SensorServiceOuterClass.SensorUpdateResponse.newBuilder()
                                .setSuccess(false)
                                .setMessage("Fehler: " + e.getMessage())
                                .setReceivedCount(0)
                                .build();
                responseObserver.onNext(response);
                responseObserver.onCompleted();
            }
        }
    }
}