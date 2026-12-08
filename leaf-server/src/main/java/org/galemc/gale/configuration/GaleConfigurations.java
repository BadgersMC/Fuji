// Gale - Gale configuration

package org.galemc.gale.configuration;

import com.google.common.collect.Table;
import com.mojang.logging.LogUtils;
import io.leangen.geantyref.TypeToken;
import io.papermc.paper.configuration.Configuration;
import io.papermc.paper.configuration.ConfigurationPart;
import io.papermc.paper.configuration.Configurations;
import io.papermc.paper.configuration.NestedSetting;
import io.papermc.paper.configuration.PaperConfigurations;
import io.papermc.paper.configuration.mapping.InnerClassFieldDiscoverer;
import io.papermc.paper.configuration.serializer.*;
import io.papermc.paper.configuration.serializer.collection.TableSerializer;
import io.papermc.paper.configuration.serializer.collection.map.FastutilMapSerializer;
import io.papermc.paper.configuration.serializer.collection.map.MapSerializer;
import io.papermc.paper.configuration.serializer.registry.RegistryHolderSerializer;
import io.papermc.paper.configuration.serializer.registry.RegistryValueSerializer;
import io.papermc.paper.configuration.type.*;
import io.papermc.paper.configuration.type.number.DoubleOr;
import io.papermc.paper.configuration.type.number.IntOr;
import io.papermc.paper.configuration.type.time.Duration;
import io.papermc.paper.configuration.type.time.DurationOrDisabled;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.geysermc.configurate.yaml.YamlConfigurationLoader;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.objectmapping.ObjectMapper;
import org.spongepowered.configurate.transformation.ConfigurationTransformation;
import org.spongepowered.configurate.transformation.TransformAction;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

import static io.leangen.geantyref.GenericTypeReflector.erase;

@NullMarked
@SuppressWarnings("Convert2Diamond")
public class GaleConfigurations extends Configurations<GaleGlobalConfiguration, GaleWorldConfiguration> {

    private static final Logger LOGGER = LogUtils.getLogger();
    static final String GLOBAL_CONFIG_FILE_NAME = "gale-global.yml";
    static final String WORLD_DEFAULTS_CONFIG_FILE_NAME = "gale-world-defaults.yml";
    static final String WORLD_CONFIG_FILE_NAME = "gale-world.yml";
    public static final String CONFIG_DIR = "config";

    private static final String GLOBAL_HEADER = String.format("""
        This is the global configuration file for Gale.
        As you can see, there's a lot to configure. Some options may impact gameplay, so use
        with caution, and make sure you know what each option does before configuring.
        
        If you need help with the configuration or have any questions related to Gale,
        join us in our Discord, or check the GitHub Wiki pages.
        
        The world configuration options are inside
        their respective world folder. The files are named %s
        
        Wiki: https://github.com/GaleMC/Gale/wiki
        Discord: https://discord.gg/gwezNT8c24""", WORLD_CONFIG_FILE_NAME);

    private static final String WORLD_DEFAULTS_HEADER = """
        This is the world defaults configuration file for Gale.
        As you can see, there's a lot to configure. Some options may impact gameplay, so use
        with caution, and make sure you know what each option does before configuring.
        
        If you need help with the configuration or have any questions related to Gale,
        join us in our Discord, or check the GitHub Wiki pages.
        
        Configuration options here apply to all worlds, unless you specify overrides inside
        the world-specific config file inside each world folder.
        
        Wiki: https://github.com/GaleMC/Gale/wiki
        Discord: https://discord.gg/gwezNT8c24""";

    private static final Function<ContextMap, String> WORLD_HEADER = map -> String.format("""
            This is a world configuration file for Gale.
            This file may start empty but can be filled with settings to override ones in the %s/%s
            
            World: %s""",
        CONFIG_DIR,
        WORLD_DEFAULTS_CONFIG_FILE_NAME,
        map.require(WORLD_KEY)
    );

    private static final String MOVED_NOTICE = """
        The global and world default configuration files have moved to %s
        and the world-specific configuration file has been moved inside
        the respective world folder.
        
        See https://github.com/GaleMC/Gale/wiki for more information.
        """;

    public GaleConfigurations(final Path globalFolder) {
        super(globalFolder, GaleGlobalConfiguration.class, GaleWorldConfiguration.class, GLOBAL_CONFIG_FILE_NAME, WORLD_DEFAULTS_CONFIG_FILE_NAME, WORLD_CONFIG_FILE_NAME);
    }

    @Override
    protected YamlConfigurationLoader.Builder createLoaderBuilder() {
        return super.createLoaderBuilder()
            .defaultOptions(GaleConfigurations::defaultOptions);
    }

    private static ConfigurationOptions defaultOptions(ConfigurationOptions options) {
        return options.serializers(builder -> builder
            .register(MapSerializer.TYPE, new MapSerializer(false))
            .register(new EnumValueSerializer())
            .register(new ComponentSerializer())
            .register(IntOr.Default.SERIALIZER)
            .register(IntOr.Disabled.SERIALIZER)
            .register(DoubleOr.Default.SERIALIZER)
            .register(DoubleOr.Disabled.SERIALIZER)
            .register(BooleanOrDefault.class, BooleanOrDefault.SERIALIZER)
            .register(Duration.SERIALIZER)
            .register(DurationOrDisabled.SERIALIZER)
            .register(NbtPathSerializer.SERIALIZER)
            .register(IdentifierSerializer.INSTANCE)
        );
    }

    @Override
    protected ObjectMapper.Factory.Builder createGlobalObjectMapperFactoryBuilder() {
        return defaultGlobalFactoryBuilder(super.createGlobalObjectMapperFactoryBuilder());
    }

    private static ObjectMapper.Factory.Builder defaultGlobalFactoryBuilder(ObjectMapper.Factory.Builder builder) {
        return builder.addDiscoverer(InnerClassFieldDiscoverer.globalConfig(PaperConfigurations.defaultFieldProcessors()));
    }

    @Override
    protected YamlConfigurationLoader.Builder createGlobalLoaderBuilder(final ContextMap contextMap) {
        final RegistryAccess registryAccess = contextMap.require(REGISTRY_ACCESS);
        return super.createGlobalLoaderBuilder(contextMap)
            .defaultOptions((options) -> defaultGlobalOptions(registryAccess, options));
    }

    private static ConfigurationOptions defaultGlobalOptions(RegistryAccess registryAccess, ConfigurationOptions options) {
        return options
            .header(GLOBAL_HEADER)
            .serializers(builder -> builder.register(new ServerboundPacketClassSerializer())
                .register(new RegistryValueSerializer<>(new TypeToken<DataComponentType<?>>() {}, registryAccess, Registries.DATA_COMPONENT_TYPE, false))
            );
    }

    @Override
    public GaleGlobalConfiguration initializeGlobalConfiguration(final DedicatedServer server) throws ConfigurateException {
        GaleGlobalConfiguration configuration = super.initializeGlobalConfiguration(server);
        GaleGlobalConfiguration.set(configuration);
        return configuration;
    }

    private static final Map<ContextMap, GaleWorldConfiguration> WORLD_CONFIG_INSTANCES = Collections.synchronizedMap(new WeakHashMap<>());

    private static GaleWorldConfiguration createWorldConfigInstance(final ContextMap contextMap) {
        return WORLD_CONFIG_INSTANCES.computeIfAbsent(contextMap, map -> new GaleWorldConfiguration(map.require(WORLD_KEY)));
    }

    @Override
    protected ObjectMapper.Factory.Builder createWorldObjectMapperFactoryBuilder(final ContextMap contextMap) {
        return super.createWorldObjectMapperFactoryBuilder(contextMap)
            .addNodeResolver(new NestedSetting.Factory())
            .addDiscoverer(InnerClassFieldDiscoverer.galeWorldConfig(createWorldConfigInstance(contextMap), PaperConfigurations.defaultFieldProcessors()));
    }

    @Override
    protected YamlConfigurationLoader.Builder createWorldConfigLoaderBuilder(final ContextMap contextMap) {
        final RegistryAccess access = contextMap.require(REGISTRY_ACCESS);
        return super.createWorldConfigLoaderBuilder(contextMap)
            .defaultOptions(options -> options
                .header(contextMap.require(WORLD_KEY).equals(WORLD_DEFAULTS_KEY) ? WORLD_DEFAULTS_HEADER : WORLD_HEADER.apply(contextMap))
                .serializers(serializers -> serializers
                    .register(new TypeToken<Reference2IntMap<?>>() {}, new FastutilMapSerializer.SomethingToPrimitive<Reference2IntMap<?>>(Reference2IntOpenHashMap::new, Integer.TYPE))
                    .register(new TypeToken<Reference2LongMap<?>>() {}, new FastutilMapSerializer.SomethingToPrimitive<Reference2LongMap<?>>(Reference2LongOpenHashMap::new, Long.TYPE))
                    .register(new TypeToken<Table<?, ?, ?>>() {}, new TableSerializer())
                    .register(StringRepresentableSerializer::isValidFor, new StringRepresentableSerializer())
                    .register(EngineMode.SERIALIZER)
                    .register(new RegistryValueSerializer<>(new TypeToken<EntityType<?>>() {}, access, Registries.ENTITY_TYPE, true))
                    .register(new RegistryValueSerializer<>(Item.class, access, Registries.ITEM, true))
                    .register(new RegistryHolderSerializer<>(Item.class, access, Registries.ITEM, true))
                )
            );
    }

    @Override
    protected void applyWorldConfigTransformations(final ContextMap contextMap, final ConfigurationNode node, final @Nullable ConfigurationNode defaultsNode) throws ConfigurateException {
        final ConfigurationNode version = node.node(Configuration.VERSION_FIELD);
        final Identifier worldKey = contextMap.require(WORLD_KEY);
        if (version.virtual()) {
            LOGGER.warn("The Gale world config file for {} didn't have a version set, assuming latest", worldKey);
            version.raw(GaleWorldConfiguration.CURRENT_VERSION);
        }
        if (GaleRemovedConfigurations.REMOVED_WORLD_PATHS.length > 0) {
            ConfigurationTransformation.Builder builder = ConfigurationTransformation.builder();
            for (NodePath path : GaleRemovedConfigurations.REMOVED_WORLD_PATHS) {
                builder.addAction(path, TransformAction.remove());
            }
            builder.build().apply(node);
        }
        // ADD FUTURE TRANSFORMS HERE
    }

    @Override
    protected void applyGlobalConfigTransformations(final ContextMap contextMap, ConfigurationNode node) throws ConfigurateException {
        if (GaleRemovedConfigurations.REMOVED_GLOBAL_PATHS.length > 0) {
            ConfigurationTransformation.Builder builder = ConfigurationTransformation.builder();
            for (NodePath path : GaleRemovedConfigurations.REMOVED_GLOBAL_PATHS) {
                builder.addAction(path, TransformAction.remove());
            }
            builder.build().apply(node);
        }
        // ADD FUTURE TRANSFORMS HERE
    }

    @Override
    public GaleWorldConfiguration createWorldConfig(final ContextMap contextMap) {
        final String levelKey = contextMap.require(WORLD_KEY).toString();
        try {
            return super.createWorldConfig(contextMap);
        } catch (IOException exception) {
            throw new RuntimeException("Could not create Gale world config for " + levelKey, exception);
        }
    }

    @Override
    protected boolean isConfigType(final Type type) {
        return ConfigurationPart.class.isAssignableFrom(erase(type));
    }

    public void reloadConfigs(MinecraftServer server) {
        try {
            this.initializeGlobalConfiguration(this.createGlobalContextMap((DedicatedServer) server).build(), reloader(this.globalConfigClass, GaleGlobalConfiguration.get()));
            this.initializeWorldDefaultsConfiguration(server.registryAccess());
            for (ServerLevel level : server.getAllLevels()) {
                final ContextMap contextMap = PaperConfigurations.createWorldContextMap(
                    level.getServer().storageSource.getDimensionPath(level.dimension()), level.dimension().identifier(),
                    level.registryAccess(), level.getGameRules());
                WORLD_CONFIG_INSTANCES.put(contextMap, level.galeConfig());
                this.createWorldConfig(contextMap, reloader(this.worldConfigClass, level.galeConfig()));
            }
        } catch (Exception ex) {
            throw new RuntimeException("Could not reload Gale configuration files", ex);
        }
    }

    // Preserve the legacy Gale configuration view exposed to Bukkit plugins.
    public org.bukkit.configuration.file.YamlConfiguration createLegacyObject(final MinecraftServer server) {
        final org.bukkit.configuration.file.YamlConfiguration global = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(this.globalFolder.resolve(this.globalConfigFileName).toFile());
        final org.bukkit.configuration.ConfigurationSection worlds = global.createSection("__________WORLDS__________");
        worlds.set("__defaults__", org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(this.globalFolder.resolve(this.defaultWorldConfigFileName).toFile()));
        for (final ServerLevel level : server.getAllLevels()) {
            worlds.set(level.getWorld().getName(), org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(this.getWorldConfigFile(level).toFile()));
        }
        return global;
    }

    public static GaleConfigurations setup(final Path configDir) throws Exception {
        try {
            PaperConfigurations.createDirectoriesSymlinkAware(configDir);
            return new GaleConfigurations(configDir);
        } catch (final IOException ex) {
            throw new RuntimeException("Could not setup GaleConfigurations", ex);
        }
    }

    @Override
    protected int globalConfigVersion() {
        return GaleGlobalConfiguration.CURRENT_VERSION;
    }

    @Override
    protected int worldConfigVersion() {
        return GaleWorldConfiguration.CURRENT_VERSION;
    }

}
