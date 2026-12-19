# unetstack-notes

Notes and tooling for UnetStack research (underwater acoustic networking).
Handbook: https://unetstack.net/handbook/

## Install

```bash
./install.sh
```

> Re-runnable: skips steps already done.  
> Nothing touches system packages or shell rc files.  

**Self-contained** install into `~/unetstack/` — no sudo, no system Java:

- `jdk8/` — Temurin JDK 8 (UnetStack requires Java 8)
- `unet-7.0.0/` — UnetStack community edition simulator bundle
- `.env` — env vars (`JAVA_HOME`, `PATH`, `UNET_HOME`, `UNET_CLASSPATH`)
- `launch_unet` — runs the simulator

## After install

```bash
cd ~/unetstack; source ~/unetstack/.env  # once per shell

launch_unet unet-7.0.0/samples/2-node-network.groovy   # start a 2 node simulation
```

The simulation prints node endpoints until Ctrl-C:

```
Node A: tcp://localhost:1101, http://localhost:8081/
Node B: tcp://localhost:1102, http://localhost:8082/
```

Open the `URL`s for a command shell per node. 

> Try `tell 0, 'hello!'` on node A — see handbook ch. 2.

## Bundle layout — where things live

Everything below is inside `~/unetstack/unet-7.0.0/`:

| Dir | What it is | Input or output? |
|---|---|---|
| `samples/` | Nodes `2-node-network.groovy` (ch. 2), MAC agent (`MySimplestMac.groovy`, `MySimpleThrottledMac.groovy`, `MySimpleHandshakeMac.groovy` — ch. 33/ch. 37), Traffic generation and Channel Modeling `aloha.groovy` (ch. 34) | read-only reference |
| `etc/` | `setup.groovy` (default agent stack), `startup.groovy`, `fshrc.groovy` (shell config) | **input** — edit to change stack behavior |
| `classes/` | Your **agent classes** — e.g. `MyMac.groovy` (a `UnetAgent` implementation). Loadable via `container.add 'mac', new MyMac()` or a `stack:` script | **input** — protocol code goes here |
| `scripts/` | Your **shell macros** — `.groovy` scripts runnable by name from a node shell (e.g. `myscript` runs `myscript.groovy`) | **input** — automation/commands go here |
| `logs/` | `log-*.txt` + `trace.json` event trace (handbook ch. 34.6) | output — accumulates, run `launch_unet --clean <simulation>` runs simulation with clean logs |
| `store/` | Agent-persisted state via fjåge `Store` API — serialized objects per agent (e.g. Scheduler jobs, ch. 29 and ch. 36.3) | output — safe to wipe for sims |


### Where do my files go?

```
unetstack-notes/                  # this repo — your research code
├── sim/
│   └── my-sim.groovy             # simulation script (experiment definition)
│                                 #   run: launch_unet --clean sim/my-sim.groovy
└── ...

~/unetstack/unet-7.0.0/
├── classes/
│   └── MyMac.groovy              # agent class (protocol logic)
│                                 #   load: container.add 'mac', new MyMac()
├── scripts/
│   └── myscript.groovy           # node-shell macro, run by name inside a shell
└── samples/                      # reference sims (read-only)
```

## Workflow

The workflow is **pure Groovy, no compile step**: sim scripts are interpreted,
agent `.groovy` files in `classes/` compile in-memory on load, `etc/*.groovy`
are source. Compilation (`.class` files) only matters later for hardware
deployment.

```bash
source ~/unetstack/.env

# run a simulation script (realtime or discrete-event)
launch_unet path/to/my-sim.groovy

# wipe logs/, tmp/, store/ inside the bundle before running (they accumulate)
launch_unet --clean path/to/my-sim.groovy
```

Notes:

- Simulations write `logs/` (includes `trace.json`) inside the bundle dir
  (`unet-7.0.0/logs/`), not your cwd — handbook ch. 34.6.
- Custom agent code goes in `unet-7.0.0/classes/` — Groovy/Java sources there are
  loadable via `container.add 'name', new MyAgent()` — handbook ch. 33.
- `unet-7.0.0/scripts/` holds ad-hoc Groovy scripts runnable by name from a node
  shell; `etc/setup.groovy` / `etc/startup.groovy` are the boot hooks that define
  the default agent stack — see the READMEs inside those dirs.

## Uninstall

```bash
rm -rf ~/unetstack
# that's everything — logs/, classes/, scripts/ all live inside the bundle
# removing the toolchain includes classes/, scripts/, etc/ which may hold your agent
# code and config; back those up first (or keep them in this repo via symlinks)
```
