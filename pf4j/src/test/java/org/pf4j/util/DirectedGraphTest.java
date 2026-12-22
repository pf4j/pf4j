/*
 * Copyright 2015 Decebal Suiu
 *
 * Licensed under the Apache License, Version 2.0 (the 'License');
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an 'AS IS' BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.pf4j.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author Decebal Suiu
 */
class DirectedGraphTest {

    private static DirectedGraph<Character> graph;

    @BeforeEach
    public void setUp() {
        graph = new DirectedGraph<>();

        // add vertex
        graph.addVertex('A');
        graph.addVertex('B');
        graph.addVertex('C');
        graph.addVertex('D');
        graph.addVertex('E');
        graph.addVertex('F');
        graph.addVertex('G');

        // add edges
        graph.addEdge('A', 'B');
        graph.addEdge('B', 'C');
        graph.addEdge('B', 'F');
        graph.addEdge('D', 'E');
        graph.addEdge('F', 'G');
    }

    @Test
    void reverseTopologicalSort() {
        List<Character> result = graph.reverseTopologicalSort();
        // several orders are valid (A and D are both roots), so check the ordering constraints instead of one fixed list
        assertTopologicalOrder(result, true);
    }

    @Test
    void topologicalSort() {
        List<Character> result = graph.topologicalSort();
        // several orders are valid (A and D are both roots), so check the ordering constraints instead of one fixed list
        assertTopologicalOrder(result, false);
    }

    @Test
    void inDegree() {
        Map<Character, Integer> result = graph.inDegree();
        Map<Character, Integer> expected = new HashMap<>(7);
        expected.put('A', 0);
        expected.put('B', 1);
        expected.put('C', 1);
        expected.put('D', 0);
        expected.put('E', 1);
        expected.put('F', 1);
        expected.put('G', 1);
        assertEquals(expected, result);
    }

    @Test
    void outDegree() {
        Map<Character, Integer> result = graph.outDegree();
        Map<Character, Integer> expected = new HashMap<>(7);
        expected.put('A', 1);
        expected.put('B', 2);
        expected.put('C', 0);
        expected.put('D', 1);
        expected.put('E', 0);
        expected.put('F', 1);
        expected.put('G', 0);
        assertEquals(expected, result);
    }

    @Test
    void getNeighbors() {
        List<Character> result = graph.getNeighbors('B');
        List<Character> expected = Arrays.asList('C', 'F');
        assertEquals(expected, result);
    }

    @Test
    void removeEdge() {
        graph.removeEdge('B', 'F');
        List<Character> result = graph.getNeighbors('B');
        List<Character> expected = Arrays.asList('C');
        assertEquals(expected, result);
    }

    @Test
    void removeVertex() {
        graph.removeVertex('B');
        assertFalse(graph.containsVertex('B'));
        assertTrue(graph.getNeighbors('A').isEmpty());

        Map<Character, Integer> expected = new HashMap<>(6);
        expected.put('A', 0);
        expected.put('C', 0);
        expected.put('D', 0);
        expected.put('E', 1);
        expected.put('F', 0);
        expected.put('G', 1);
        assertEquals(expected, graph.inDegree());

        List<Character> result = graph.topologicalSort();
        assertNotNull(result);
        assertFalse(result.contains('B'));
    }

    @Test
    void removeVertexWithParallelEdgesAndSelfLoop() {
        graph.addEdge('A', 'B');
        graph.addEdge('B', 'B');
        graph.addEdge('D', 'B');

        graph.removeVertex('B');

        assertTrue(graph.isDag());
        assertTrue(graph.getNeighbors('A').isEmpty());
        assertEquals(Arrays.asList('E'), graph.getNeighbors('D'));
    }

    @Test
    void addEdge() {
        graph.addEdge('B', 'G');
        List<Character> result = graph.getNeighbors('B');
        List<Character> expected = Arrays.asList('C', 'F', 'G');
        assertEquals(expected, result);
    }

    @Test
    void addVertex() {
        graph.addVertex('H');
        assertTrue(graph.containsVertex('H'));
    }

    @Test
    void containsVertex() {
        assertTrue(graph.containsVertex('A'));
    }


    private static void assertTopologicalOrder(List<Character> result, boolean reverse) {
        assertNotNull(result);
        assertEquals(7, result.size());
        assertEquals(new HashSet<>(Arrays.asList('A', 'B', 'C', 'D', 'E', 'F', 'G')), new HashSet<>(result));
        char[][] edges = { {'A', 'B'}, {'B', 'C'}, {'B', 'F'}, {'D', 'E'}, {'F', 'G'} };
        for (char[] edge : edges) {
            int from = result.indexOf(edge[0]);
            int to = result.indexOf(edge[1]);
            assertTrue(reverse ? to < from : from < to, "edge " + edge[0] + " -> " + edge[1] + " violated in " + result);
        }
    }

}
