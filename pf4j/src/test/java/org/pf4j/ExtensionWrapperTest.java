/*
 * Copyright (C) 2012-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.pf4j;

import org.junit.jupiter.api.Test;
import org.pf4j.test.TestExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExtensionWrapperTest {

    @Test
    public void testCompareToWithOrdinalsFarApart() {
        ExtensionWrapper<TestExtension> first = createExtensionWrapper(Integer.MIN_VALUE);
        ExtensionWrapper<TestExtension> second = createExtensionWrapper(1);

        assertTrue(first.compareTo(second) < 0);
        assertTrue(second.compareTo(first) > 0);
    }

    @Test
    public void testCompareToWithEqualOrdinals() {
        ExtensionWrapper<TestExtension> first = createExtensionWrapper(Integer.MAX_VALUE);
        ExtensionWrapper<TestExtension> second = createExtensionWrapper(Integer.MAX_VALUE);

        assertEquals(0, first.compareTo(second));
    }

    @Test
    public void testSortByOrdinal() {
        ExtensionWrapper<TestExtension> min = createExtensionWrapper(Integer.MIN_VALUE);
        ExtensionWrapper<TestExtension> zero = createExtensionWrapper(0);
        ExtensionWrapper<TestExtension> max = createExtensionWrapper(Integer.MAX_VALUE);

        List<ExtensionWrapper<TestExtension>> list = new ArrayList<>();
        list.add(max);
        list.add(min);
        list.add(zero);
        Collections.sort(list);

        List<ExtensionWrapper<TestExtension>> expected = new ArrayList<>();
        expected.add(min);
        expected.add(zero);
        expected.add(max);
        assertEquals(expected, list);
    }

    private ExtensionWrapper<TestExtension> createExtensionWrapper(int ordinal) {
        return new ExtensionWrapper<>(new ExtensionDescriptor(ordinal, TestExtension.class), new DefaultExtensionFactory());
    }

}
