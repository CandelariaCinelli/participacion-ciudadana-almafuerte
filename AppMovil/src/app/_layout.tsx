import { Stack } from 'expo-router';

export default function RootLayout() {
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: '#F4F7F6' } }}>
      <Stack.Screen name="index" options={{ title: 'AlmaVota' }} />
    </Stack>
  );
}