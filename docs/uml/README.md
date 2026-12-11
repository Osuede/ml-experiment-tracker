# Diagrams

Each `.puml` file is the PlantUML source; the `.png` next to it is the rendered picture. Edit the
source, then render again (see below) so the pictures stay in step.

## Use cases

![Use case diagram](01-use-case.png)

## Classes

The class diagram is wide; open [02-class-diagram.png](02-class-diagram.png) on its own to zoom in.

![Class diagram](02-class-diagram.png)

## UC-1 Log a run

![UC-1 sequence diagram](03-sequence-log-run.png)

## Rendering

From the repository root, with Java and a PlantUML jar (the VS Code PlantUML extension includes
one):

```
java -DPLANTUML_LIMIT_SIZE=16384 -jar plantuml.jar -tpng -Playout=smetana docs/uml/*.puml
```

`-Playout=smetana` uses PlantUML's built-in layout, so Graphviz is not needed.
`PLANTUML_LIMIT_SIZE` raises the 4096-pixel default, which would cut off the right side of the
class diagram.
