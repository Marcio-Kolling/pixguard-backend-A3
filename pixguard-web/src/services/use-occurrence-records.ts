import { useQuery } from "@tanstack/react-query";
import { occurrenceApi } from "./api";
export function useOccurrenceRecords(userId: number, syncing: boolean) {
  return useQuery({
    queryKey: ["occurrences", userId],
    queryFn: ({ signal }) => occurrenceApi.list(signal),
    retry: false,
    refetchInterval: syncing ? 5000 : false,
    refetchIntervalInBackground: false,
    refetchOnWindowFocus: syncing ? "always" : false,
    refetchOnReconnect: syncing ? "always" : false,
  });
}
