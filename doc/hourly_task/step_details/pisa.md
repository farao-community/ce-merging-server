# Piemonte-Savoie X-Nodes special treatments
## Displacement
In the case of Piemonte-Savoie HVDC, the border must be "moved" to different terminals. In the network model, this means transforming some X-Nodes into normal nodes, and vice versa:
- **FFG.IL/11/12/13/14** become X-Nodes (**XFG**...)
- **XPI_GI11/12** become normal Italian nodes (**IPI**...)

![PiSa before renaming](pisa_before.png)

becomes :

![PiSa after renaming](pisa_after.png)


You can find more information in [GridCapa's documentation](https://gridcapa.github.io/docs/process-documentation/in-cc/import-ec/process-description#pisa-hvdc-alignment).

To achieve this, because two kinds of nodes are changed at the same time, the following steps must be performed in order:
- Check if any defined line would become a line between X-Nodes. If such a case arise :
  - if the line is disconnected, remove it from the network,
  - if not, stop there and raise an exception.
- Depending on the appearance/disappearance of boundary lines, some [tie lines](https://javadoc.io/doc/com.powsybl/powsybl-core/latest/com/powsybl/iidm/network/TieLine.html) may no longer exist; these are deleted early to allow the desired network elements to be created.
- Handle the change of line type : 
  - A [boundary line](https://javadoc.io/doc/com.powsybl/powsybl-core/latest/com/powsybl/iidm/network/BoundaryLine.html) could become a [simple line](https://javadoc.io/doc/com.powsybl/powsybl-core/2.6.1/com/powsybl/iidm/network/Line.html), or the other way around,
  - There could also be a boundary line that must be "inverted": in addition to the name changes, the terminal data must come from the terminal that will become the boundary line's terminal.
- Then, all the nodes and network elements referring to them are renamed, using a custom [PowSyBl naming strategy](https://powsybl.readthedocs.io/projects/powsybl-core/en/latest/grid_features/network_modifications/topology_modifications.html#naming-strategy).
## Initial Net position adjustment
To take this displacement into account in the [initial net positions calculation](/doc/hourly_task/step_details/initialNp.md), different treatments are applied for FR and IT:

### France: during the initial NP calculation
At this phase, the four **FFG** nodes are present in the French IGM: only lines with **FFG...** nodes at one extremity are considered to identify the French future X-Nodes; excluding boundary lines yields the French side of PiSa.

It is then treated as a virtual hub in the following calculations, with its future **XFG...** name.

### Italy: after border displacement
As the initial NP computation is done country by country before the border displacement, the values are adjusted afterward.

At this step, the PiSa boundary line is present in the CGM: the line on the Italian side is identified, and its flow is added to the virtual hub exchanges.

## Target net position adjustment

There is also an adjustment to be made on target net positions, detailed in the [corresponding section](/doc/hourly_task/step_details/targetNp.md).

