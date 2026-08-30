import { useEffect, useRef, useState, useMemo } from 'react';
import { Client, type IMessage, type IFrame } from '@stomp/stompjs';

interface Subscription {
  topic: string;
  callback: (body: unknown) => void;
}

export function useWebSocket(subscriptions: Subscription[]) {
  const clientRef = useRef<Client | null>(null);
  const subsRef = useRef(subscriptions);
  const [connected, setConnected] = useState(false);
  subsRef.current = subscriptions;

  // Create a stable key from topic names so the effect re-runs when topics change
  const topicKey = useMemo(
    () => subscriptions.map((s) => s.topic).sort().join('|'),
    [subscriptions]
  );

  useEffect(() => {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const wsUrl = `${protocol}//${window.location.host}/ws`;

    const client = new Client({
      brokerURL: wsUrl,
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        setConnected(true);
        subsRef.current.forEach(({ topic, callback }) => {
          client.subscribe(topic, (message: IMessage) => {
            try {
              callback(JSON.parse(message.body));
            } catch {
              callback(message.body);
            }
          });
        });
      },
      onDisconnect: () => setConnected(false),
      onStompError: (frame: IFrame) => console.error('[WS] STOMP error', frame),
    });

    client.activate();
    clientRef.current = client;

    return () => {
      client.deactivate();
      setConnected(false);
    };
  }, [topicKey]);

  return { connected };
}
