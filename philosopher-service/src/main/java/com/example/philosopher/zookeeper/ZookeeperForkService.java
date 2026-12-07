package com.example.philosopher.zookeeper;

import java.util.List;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.recipes.locks.InterProcessMultiLock;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

// Part 3.4: second solution, each fork is a distributed lock stored in ZooKeeper.
// Curator's lock is fair: the waiting philosophers get the lock in their arrival order (no famine).
// The locks are ephemeral nodes: if a philosopher crashes, ZooKeeper frees his forks by itself.
@Service
public class ZookeeperForkService {

    private final String zookeeperUrl;
    private final int philosophersCount;

    private CuratorFramework client;
    private InterProcessMultiLock forksLock;

    public ZookeeperForkService(
        @Value("${zookeeper.url}") String zookeeperUrl,
        @Value("${philosophers.count}") int philosophersCount
    ) {
        this.zookeeperUrl = zookeeperUrl;
        this.philosophersCount = philosophersCount;
    }

    // only called in zookeeper mode, so the other modes do not need a ZooKeeper server
    public void start(int philosopherId) {
        client = CuratorFrameworkFactory.newClient(zookeeperUrl, new ExponentialBackoffRetry(1000, 3));
        client.start();

        int left = philosopherId;
        int right = (philosopherId % philosophersCount) + 1;
        // The two locks are always taken in increasing fork order (the last philosopher takes fork 1
        // first). With one global order, a cycle of philosophers each waiting for the next is impossible
        forksLock = new InterProcessMultiLock(client, List.of(
            "/philosophers/forks/" + Math.min(left, right),
            "/philosophers/forks/" + Math.max(left, right)));
    }

    // Blocks until we hold both forks
    public void takeForks(Integer philosopherId) throws InterruptedException {
        while (true) {
            try {
                forksLock.acquire();
                return;
            } catch (InterruptedException e) {
                throw e;
            } catch (Exception e) {
                // ZooKeeper unreachable: we wait and try again instead of killing the philosopher loop
                System.out.println("ZooKeeper unreachable, new try in 2 seconds : " + e.getMessage());
                Thread.sleep(2000);
            }
        }
    }

    public void releaseForks(Integer philosopherId) {
        try {
            forksLock.release();
        } catch (Exception e) {
            // if our session is lost, ZooKeeper has already deleted our lock nodes
            System.out.println("Forks of philosopher " + philosopherId + " not released : " + e.getMessage());
        }
    }

    // closing the session deletes our lock nodes, like a crash would do
    @PreDestroy
    public void stop() {
        if (client != null) {
            client.close();
        }
    }
}
