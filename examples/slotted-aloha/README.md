# Slotted ALOHA MAC example

`SlottedAlohaMac.groovy` — a `Services.MAC` agent implementing slotted ALOHA:
each reservation's `START` notification is held until the next boundary of a
slot grid aligned to `phy.time`, where slot length = PHY `frameDuration` +
`slotGuardTime`. Nodes may only begin transmission at slot boundaries — the
classic slotted-ALOHA constraint (theoretical max throughput ~0.37 vs ~0.18 for
pure ALOHA).

## Run

```bash
cp SlottedAlohaMac.groovy ~/unetstack/unet-7.0.0/classes/
~/unetstack/launch_unet ~/unetstack-notes/examples/slotted-aloha/slotted-aloha.groovy
```

3 nodes, Poisson traffic at `arrivalRate` pkt/s each, shells on
localhost:8081–8083. Watch slot alignment on a node shell:

```
> subscribe uwlink
> uwlink << new DatagramReq(to: 2, protocol: Protocol.USER, data: 'x'.bytes)
```

The `ReservationStatusNtf START` times should cluster on slot boundaries.

## Tunables

- `arrivalRate` (sim script) — offered load; sweep it for throughput curves
- `slotGuardTime` (agent param, seconds) — read once at `startup()`; set it
  before the agent starts (e.g. in the stack script) or restart to apply
- `slotUs` derives from `phy[DATA].frameDuration` — slot always fits one frame

## Notes

- Slot alignment across nodes assumes synchronized clocks — the default
  stack's `ranging` agent provides this.
- One frame per reservation is assumed; `duration` > slot length will overlap
  the next slot (use `recommendedReservationDuration` on clients).
- Same `.groovy` deploys unchanged to a Subnero modem: upload to `classes/`
  via web UI, `container.add 'mac', new SlottedAlohaMac()`.
