"use client";
import { useCallback, useEffect, useState } from "react";
import { api, ApiError } from "./client";

export function useApi<T>(path: string) {
  const [revision, setRevision] = useState(0);
  const [state, setState] = useState<{ path: string; data?: T; error?: ApiError }>({ path: "" });
  useEffect(() => {
    let current = true;
    api<T>(path).then(data => { if (current) setState({ path, data }); })
      .catch(error => { if (current) setState({ path, error }); });
    return () => { current = false; };
  }, [path, revision]);
  const reload = useCallback(() => setRevision(value => value + 1), []);
  return { data: state.path === path ? state.data : undefined,
    error: state.path === path ? state.error : undefined,
    loading: state.path !== path, reload };
}
