# German internal HVDCs
Some German nodes are considered as internal HVDCs, but they are not X-Nodes, because Germany is modeled as a unique country. A different approach is used for these nodes, as described on this page.
## Modelisation
To describe the internal HVDCs, there is a dedicated block in the virtual hub configuration as below :
![configuration extract with internal HVDC](internalHvdcConfig.png)


The above configuration describe what is called a P2P HVDC (point-to-point). It means two stations (Osterath and Philippsburg here) are linked through this HVDC, by the defined lines. Graphically, it can be represented like follows : 

![P2P example](P2P_HVDC.svg)

There could also be multi-terminal (MT) HVDC as depicted below :

![MT example](MT_HVDC.svg)

![MT configuration](MT_cfg.png)

## Mapping and flow calculation

When an internal HVDC is encountered in the configuration, the CGM value should be based on the NPF.

For each line of a pole :
- Find the NPF entry that has an MRID starting with **DEINT-** and ending with the line id.
  - If there is none, throw an error
- Get the value at the position corresponding to the task timestamp, denoted by $f$:
- The value $-f$ is attributed to the $from$ node, and $+f$ to the $to$ node
- The flow $F$  on a given node is : $F_{node}= \sum\limits_{node \in line} \pm f_{line}$
- Then, update the CGM terminal corresponding to the node with this value, depending on the active power [generation](https://powsybl.readthedocs.io/projects/powsybl-core/en/stable/grid_model/network_subnetwork.html#generator) and [load](https://powsybl.readthedocs.io/projects/powsybl-core/en/stable/grid_model/network_subnetwork.html#load) values in the input IGM :
  - If the node's $generation \ne 0$, set the load to $0$ and the generation to $+F_{node}$
  - If $generation =0$ and $load \ne 0$, update the load to $-F_{node}$
  - If both are $0$, set the generation to $+F_{node}$

Here is an example of **D4** input with the generations and loads:

![UCTE example](Ultranet_UCTE.png)


To ensure that the CGM value exactly matches the NPF value, this treatment is performed toward the end of the process to avoid shifts, losses, etc.

The value update is done only if the line is not in outage; a line is considered in outage if one of its two terminals is disconnected from the network. 

In addition to the usual network status, the associated transformers must also be checked: if none of the terminals of any of these transformers is connected, the terminal is also considered in outage.