# Italian bidding zones post-processing

## Context
For Italian nodes, we need a way to pass the information about which node belongs to which bidding zone, but without having the internal bidding zones file as an output.

To achieve this, the chosen solution was to have these in the CGM, using the header comments of the file and ordering the Italian nodes by bidding zone, i.e. :

![Italian bidding zones UCTE example](itaBzUcte.png)

In the **##ZIT** block, every node between the first and last defined in the comment are defined as part of the corresponding bidding zone, hence the need to reorder these because it wouldn't work with standard (alphanumerical) ordering.

## Implementation
To do this, we use a [UCTE export post-processor](https://powsybl.readthedocs.io/projects/powsybl-core/en/latest/grid_exchange_formats/ucte/export.html#options) that we pass in a call to [*Network::write*](https://javadoc.io/doc/com.powsybl/powsybl-core/latest/com/powsybl/iidm/network/Network.html#write(com.powsybl.iidm.network.ExportersLoader,java.lang.String,java.util.Properties,com.powsybl.commons.datasource.DataSource)).

It gives the possibility to override the node ordering, and to modify comment section, which is precisely what we need.

As inputs we have :
- The current [Network]([Network](https://powsybl.readthedocs.io/projects/powsybl-core/en/stable/grid_model/network_subnetwork.html#network)) object we are working with,
- The representation of this same network in UCTE format, to be written to the actual UCTE file - a [UcteNetwork](https://javadoc.io/static/com.powsybl/powsybl-ucte-network/7.3.0/com.powsybl.ucte.network/com/powsybl/ucte/network/UcteNetwork.html) instance,
- A context for the export, for example to access a reportNode $→$ not used in this process.

To have the information we need in the **Network**, we first assign to each node its bidding zone :
- Iterate through the bidding zones (defined in the input) that have an interval containing the task's target date,
- For each, get its node list,
- For each node in the list, get the corresponding network bus (such as $bus.id = nodeName$)
- Put the bidding zone in a [custom property](https://javadoc.io/static/com.powsybl/powsybl-core/7.3.0/com/powsybl/iidm/network/BasePropertiesHolder.html) of the bus that we call $internalBiddingZone$.

We then generate the required information in the aforementioned format. 

For the **##ZIT**  block, node ordering compares firstly the bidding zone, then use the natural order; if there is no associated bidding zone ( $⇔$ node wasn't in the input file), it goes to the **UNMAPPED** section. For other countries, there's no change.
