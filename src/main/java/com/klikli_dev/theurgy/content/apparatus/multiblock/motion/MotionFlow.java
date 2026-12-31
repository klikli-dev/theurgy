// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Exact graph reachability for motion flow: finds all edges that lie on at least one simple path between any active
 * source node and any active sink node in an undirected multigraph.
 * <p>
 * Implemented iteratively with Tarjan's biconnected components on an augmented graph with a super-source, a super-sink
 * and a closing edge between them, running in {@code O(V + E)} time without recursion.
 */
public final class MotionFlow {

    private static final int SUPER_SOURCE = 0;
    private static final int SUPER_SINK = 1;
    private static final int CLOSING_EDGE_ID = 0;

    private MotionFlow() {
    }

    /**
     * An undirected edge between {@code a} and {@code b}, carrying an arbitrary tag (for example a drive belt).
     */
    public record Edge<T>(Object a, Object b, T tag) {
    }

    /**
     * @param edges   all undirected edges of the group
     * @param sources active source nodes (engines delivering motion)
     * @param sinks   active sink nodes (consumers demanding motion)
     * @return tags of every edge that lies on at least one simple path from any node in {@code sources} to any node in
     * {@code sinks}
     */
    public static <T> Set<T> activeEdges(List<Edge<T>> edges, Set<?> sources, Set<?> sinks) {
        if (edges.isEmpty() || sources.isEmpty() || sinks.isEmpty()) {
            return Set.of();
        }

        Map<Object, Integer> nodeIds = new HashMap<>();
        List<int[]> realEdges = new ArrayList<>(edges.size());
        List<T> realTags = new ArrayList<>(edges.size());
        int nextNodeId = 2;

        for (Edge<T> edge : edges) {
            if (edge.a().equals(edge.b())) {
                continue;
            }
            int u = nodeIds.computeIfAbsent(edge.a(), k -> -1);
            if (u == -1) {
                u = nextNodeId++;
                nodeIds.put(edge.a(), u);
            }
            int v = nodeIds.computeIfAbsent(edge.b(), k -> -1);
            if (v == -1) {
                v = nextNodeId++;
                nodeIds.put(edge.b(), v);
            }
            realEdges.add(new int[]{u, v});
            realTags.add(edge.tag());
        }

        int realCount = realEdges.size();
        if (realCount == 0) {
            return Set.of();
        }

        List<Integer> activeSources = new ArrayList<>();
        for (Object source : sources) {
            Integer id = nodeIds.get(source);
            if (id != null) {
                activeSources.add(id);
            }
        }
        if (activeSources.isEmpty()) {
            return Set.of();
        }

        List<Integer> activeSinks = new ArrayList<>();
        for (Object sink : sinks) {
            Integer id = nodeIds.get(sink);
            if (id != null) {
                activeSinks.add(id);
            }
        }
        if (activeSinks.isEmpty()) {
            return Set.of();
        }

        int vertexCount = nextNodeId;
        int totalEdges = 1 + realCount + activeSources.size() + activeSinks.size();
        int halfEdgeCount = totalEdges * 2;

        int[] head = new int[vertexCount];
        Arrays.fill(head, -1);
        int[] to = new int[halfEdgeCount];
        int[] eid = new int[halfEdgeCount];
        int[] next = new int[halfEdgeCount];
        int arcCount = 0;

        //edgeId 0: closing edge between super-source and super-sink
        arcCount = addUndirectedEdge(head, to, eid, next, arcCount, SUPER_SOURCE, SUPER_SINK, CLOSING_EDGE_ID);

        //edgeId 1..realCount: real edges
        int nextEdgeId = 1;
        for (int[] real : realEdges) {
            arcCount = addUndirectedEdge(head, to, eid, next, arcCount, real[0], real[1], nextEdgeId++);
        }

        //virtual edges from super-source to active sources and from super-sink to active sinks
        for (int sourceId : activeSources) {
            arcCount = addUndirectedEdge(head, to, eid, next, arcCount, SUPER_SOURCE, sourceId, nextEdgeId++);
        }
        for (int sinkId : activeSinks) {
            arcCount = addUndirectedEdge(head, to, eid, next, arcCount, SUPER_SINK, sinkId, nextEdgeId++);
        }

        int[] disc = new int[vertexCount];
        Arrays.fill(disc, -1);
        int[] low = new int[vertexCount];
        int timer = 0;

        int[] edgeStack = new int[totalEdges];
        int edgeTop = 0;

        int[] stackNode = new int[vertexCount];
        int[] stackParentEdge = new int[vertexCount];
        int[] stackArc = new int[vertexCount];
        int stackTop = 0;

        disc[SUPER_SOURCE] = low[SUPER_SOURCE] = timer++;
        stackNode[stackTop] = SUPER_SOURCE;
        stackParentEdge[stackTop] = -1;
        stackArc[stackTop] = head[SUPER_SOURCE];
        stackTop++;

        while (stackTop > 0) {
            int topIdx = stackTop - 1;
            int u = stackNode[topIdx];
            int arc = stackArc[topIdx];

            if (arc != -1) {
                stackArc[topIdx] = next[arc];
                int id = eid[arc];
                if (id == stackParentEdge[topIdx]) {
                    continue;
                }
                int v = to[arc];
                if (disc[v] == -1) {
                    edgeStack[edgeTop++] = id;
                    disc[v] = low[v] = timer++;
                    stackNode[stackTop] = v;
                    stackParentEdge[stackTop] = id;
                    stackArc[stackTop] = head[v];
                    stackTop++;
                } else if (disc[v] < disc[u]) {
                    edgeStack[edgeTop++] = id;
                    if (disc[v] < low[u]) {
                        low[u] = disc[v];
                    }
                }
            } else {
                stackTop--;
                if (stackTop > 0) {
                    int parentIdx = stackTop - 1;
                    int p = stackNode[parentIdx];
                    int pe = stackParentEdge[stackTop];
                    if (low[u] < low[p]) {
                        low[p] = low[u];
                    }
                    if (low[u] >= disc[p]) {
                        int popStart = edgeTop;
                        boolean hasClosing = false;
                        while (edgeTop > 0) {
                            int popped = edgeStack[--edgeTop];
                            if (popped == CLOSING_EDGE_ID) {
                                hasClosing = true;
                            }
                            if (popped == pe) {
                                break;
                            }
                        }
                        if (hasClosing) {
                            Set<T> active = new HashSet<>();
                            for (int i = edgeTop; i < popStart; i++) {
                                int id = edgeStack[i];
                                if (id >= 1 && id <= realCount) {
                                    active.add(realTags.get(id - 1));
                                }
                            }
                            return active;
                        }
                    }
                }
            }
        }

        return Set.of();
    }

    private static int addUndirectedEdge(int[] head, int[] to, int[] eid, int[] next, int arcCount,
                                         int u, int v, int edgeId) {
        to[arcCount] = v;
        eid[arcCount] = edgeId;
        next[arcCount] = head[u];
        head[u] = arcCount++;

        to[arcCount] = u;
        eid[arcCount] = edgeId;
        next[arcCount] = head[v];
        head[v] = arcCount++;

        return arcCount;
    }
}
