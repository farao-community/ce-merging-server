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
## Net position adjustment
To take this displacement into account in the [initial net positions calculation](/doc/hourly_task/step_details/initialNp.md), the following adjustments are required:

Since $XPI \\_ GI1X$ nodes will no longer be X-Nodes, the following flows are removed from Italian net positions:

$$(IPIOTA11→IPI \\_ GI11) + (IPIOTA11→IPI \\_ GI12)$$

$$= (IPIOTA11→XPI \\_ GI11) + (IPIOTA11→XPI \\_ GI12)$$ 

$FFG.IL1X$ nodes will become X-Nodes, so the following flows are added to Italian net positions:

$$(IPI \\_ GI11→XFG.IL11) + (IPI \\_ GI12→XFG.IL13)$$

$$= -(XFG.IL11→IPI \\_ GI11) - (XFG.IL13→IPI \\_ GI12)$$ 

$$= -(XFG.IL11→IPI \\_ GI11) - (XFG.IL13→IPI \\_ GI12)$$

$$= (FFG.IL12→XPI \\_ GI11) + (FFG.IL14→XPI \\_ GI12)$$

because as the border will be between $XFG.IL11/13$ and $XFG.IL12/14$, these have opposite signs.


For France, following the same logic, $FFG.IL11/13→XPI \\_ GI11/12$ must be removed from the net positions, and the following flows must be added:

$$FG.ILE12/14→XFG.IL12/14$$

$$= -IPI \\_ GI11/12 →XFG.IL11/13$$

$$= FFG.IL11/13→XPI \\_ GI11/12$$

$⇒$ it remains unchanged

