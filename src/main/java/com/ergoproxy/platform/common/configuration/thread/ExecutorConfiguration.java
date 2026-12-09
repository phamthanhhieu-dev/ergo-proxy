package com.ergoproxy.platform.common.configuration.thread;

import com.ergoproxy.platform.common.constant.Const;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class ExecutorConfiguration {
    @Bean(name = "applicationExecutor", destroyMethod = "shutdown")
    public ExecutorService applicationExecutor() {
        AtomicInteger threadNumber = new AtomicInteger();
        ThreadFactory threadFactory = task -> {
            Thread thread = new Thread(task, Const.Thread.APPLICATION + threadNumber.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };

        return new ThreadPoolExecutor(
            Const.Thread.CORE_POOL_SIZE,
            Const.Thread.MAXIMUM_POOL_SIZE,
            Const.Thread.KEEP_ALIVE_TIME,
            TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(Const.Thread.CAPACITY),
            threadFactory,
            new ThreadPoolExecutor.AbortPolicy()
        );
    }
}
