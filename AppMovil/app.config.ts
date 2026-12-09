import type { ConfigContext, ExpoConfig } from 'expo/config';

export default ({ config }: ConfigContext): ExpoConfig => {
  return {
    ...config,
    name: config.name ?? 'AppMovil',
    slug: config.slug ?? 'appmovil',
    version: config.version ?? '1.0.0',
    plugins: [...(config.plugins ?? []), 'expo-secure-store'],
  };
};
