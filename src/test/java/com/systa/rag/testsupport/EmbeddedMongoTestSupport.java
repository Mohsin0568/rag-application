package com.systa.rag.testsupport;

import de.flapdoodle.embed.mongo.commands.ServerAddress;
import de.flapdoodle.embed.mongo.distribution.Version;
import de.flapdoodle.embed.mongo.transitions.Mongod;
import de.flapdoodle.embed.mongo.transitions.RunningMongodProcess;
import de.flapdoodle.reverse.TransitionWalker;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Starts one embedded MongoDB process for the test JVM (no Docker required) and points
 * spring.data.mongodb.uri at it for every @DataMongoTest that extends this class.
 */
public abstract class EmbeddedMongoTestSupport {

	private static final TransitionWalker.ReachedState<RunningMongodProcess> MONGOD = startMongod();

	private static TransitionWalker.ReachedState<RunningMongodProcess> startMongod() {
		TransitionWalker.ReachedState<RunningMongodProcess> running = Mongod.instance().start(Version.Main.V7_0);
		Runtime.getRuntime().addShutdownHook(new Thread(() -> running.current().stop()));
		return running;
	}

	@DynamicPropertySource
	public static void mongoProperties(DynamicPropertyRegistry registry) {
		ServerAddress address = MONGOD.current().getServerAddress();
		registry.add("spring.data.mongodb.uri",
				() -> "mongodb://" + address.getHost() + ":" + address.getPort() + "/rag-application-test");
	}

}
