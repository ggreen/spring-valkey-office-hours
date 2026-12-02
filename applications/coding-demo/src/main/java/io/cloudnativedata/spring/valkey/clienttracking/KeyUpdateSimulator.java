package io.cloudnativedata.spring.valkey.clienttracking;

import io.lettuce.core.api.StatefulRedisConnection;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.CountDownLatch;

/**
 * Updates a few keys from a second connection so you can watch the invalidation messages arrive.
 * Afterwards the app keeps running: try {@code valkey-cli SET product:1 hello} in another terminal.
 */
@Component
class KeyUpdateSimulator implements ApplicationRunner {

    private final StatefulRedisConnection<String, String> tracking;
    private final StatefulRedisConnection<String, String> writer;
    private final boolean bcast;
    private final int rounds;
    private final boolean exitWhenDone;

    KeyUpdateSimulator(@Qualifier("trackingConnection") StatefulRedisConnection<String, String> tracking,
                       @Qualifier("writerConnection") StatefulRedisConnection<String, String> writer,
                       @Value("${demo.tracking.bcast:true}") boolean bcast,
                       @Value("${demo.rounds:3}") int rounds,
                       @Value("${demo.exit-when-done:false}") boolean exitWhenDone) {
        this.tracking = tracking;
        this.writer = writer;
        this.bcast = bcast;
        this.rounds = rounds;
        this.exitWhenDone = exitWhenDone;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        System.out.println("Client tracking enabled (" + (bcast ? "BCAST, prefix product:" : "default mode") + "), RESP3");
        for (int round = 1; round <= rounds; round++) {
            for (String key : new String[]{"product:1", "product:2"}) {
                if (!bcast) {
                    // Default mode: the server only tracks keys this connection has read
                    System.out.println("Tracking client reads " + key + " = " + tracking.sync().get(key));
                }
                String value = "price-" + round;
                System.out.println("Writer: SET " + key + " " + value);
                writer.sync().set(key, value);
//                Thread.sleep(500);
            }
        }
        System.out.println("Writer: DEL product:1");
        writer.sync().del("product:1");
//        Thread.sleep(500);

        if (!exitWhenDone) {
            System.out.println("Waiting for updates. Try: valkey-cli SET product:1 hello   (Ctrl-C to stop)");
            new CountDownLatch(1).await();
        }
    }
}
