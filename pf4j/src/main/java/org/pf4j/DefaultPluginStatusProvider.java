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

import org.pf4j.util.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The default implementation for {@link PluginStatusProvider}.
 * The enabled plugins are read from {@code enabled.txt} file and
 * the disabled plugins are read from {@code disabled.txt} file.
 *
 * @author Decebal Suiu
 * @author Mário Franco
 */
public class DefaultPluginStatusProvider implements PluginStatusProvider {

    private static final Logger log = LoggerFactory.getLogger(DefaultPluginStatusProvider.class);

    private final Path pluginsRoot;

    private List<String> enabledPlugins;
    private List<String> disabledPlugins;

    public DefaultPluginStatusProvider(Path pluginsRoot) {
        this.pluginsRoot = pluginsRoot;

        try {
            // create a list with plugin identifiers that should be only accepted by this manager (whitelist from plugins/enabled.txt file)
            enabledPlugins = readPluginIds(getEnabledFilePath());
            log.info("Enabled plugins: {}", enabledPlugins);

            // create a list with plugin identifiers that should not be accepted by this manager (blacklist from plugins/disabled.txt file)
            disabledPlugins = readPluginIds(getDisabledFilePath());
            log.info("Disabled plugins: {}", disabledPlugins);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
    }

    @Override
    public boolean isPluginDisabled(String pluginId) {
        if (disabledPlugins.contains(pluginId)) {
            return true;
        }

        return !enabledPlugins.isEmpty() && !enabledPlugins.contains(pluginId);
    }

    @Override
    public void disablePlugin(String pluginId) {
        if (isPluginDisabled(pluginId)) {
            // do nothing
            return;
        }

        if (enabledPlugins.size() > 1) {
            // the plugin is on the list of enabled plugins, which still names other plugins without it
            enabledPlugins.remove(pluginId);
            writeLines(enabledPlugins, getEnabledFilePath());
        } else {
            // an empty list of enabled plugins enables every plugin
            disabledPlugins.add(pluginId);
            writeLines(disabledPlugins, getDisabledFilePath());
        }
    }

    @Override
    public void enablePlugin(String pluginId) {
        if (!isPluginDisabled(pluginId)) {
            // do nothing
            return;
        }

        if (disabledPlugins.remove(pluginId)) {
            writeLines(disabledPlugins, getDisabledFilePath());
        }

        // an empty list of enabled plugins enables every plugin
        if (!enabledPlugins.isEmpty() && !enabledPlugins.contains(pluginId)) {
            enabledPlugins.add(pluginId);
            writeLines(enabledPlugins, getEnabledFilePath());
        }
    }

    private static void writeLines(List<String> lines, Path path) {
        try {
            FileUtils.writeLines(lines, path);
        } catch (IOException e) {
            throw new PluginRuntimeException(e);
        }
    }

    /**
     * Reads the plugin identifiers of a file, one on each line. Spaces around an identifier, blank lines
     * and comment lines are ignored: a blank line is not the identifier of a plugin.
     */
    private static List<String> readPluginIds(Path path) throws IOException {
        List<String> pluginIds = new ArrayList<>();
        for (String line : FileUtils.readLines(path, false)) {
            String pluginId = line.trim();
            if (!pluginId.isEmpty() && !pluginId.startsWith("#") && !pluginIds.contains(pluginId)) {
                pluginIds.add(pluginId);
            }
        }

        return pluginIds;
    }

    public Path getEnabledFilePath() {
        return getEnabledFilePath(pluginsRoot);
    }

    public Path getDisabledFilePath() {
        return getDisabledFilePath(pluginsRoot);
    }

    public static Path getEnabledFilePath(Path pluginsRoot) {
        return pluginsRoot.resolve("enabled.txt");
    }

    public static Path getDisabledFilePath(Path pluginsRoot) {
        return pluginsRoot.resolve("disabled.txt");
    }

}
