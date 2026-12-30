# Task processing - input preparation
Before merging the provided inputs, some transformations and checks must be applied to the individual inputs, as described here.

## X-Node IGM status
For every X-Node found in IGMs, the following inconsistencies are checked:
- Is there an X-Node appearing only in one IGM?
- Is there a difference in statuses between two IGMs?
- Is there an X-Node undefined in the X-Node configuration file?

If so, these discrepancies are saved in an [X-Node inconsistencies artifact](/doc/hourly_task/artifacts.md).
## NPF import
The net position file is an XML provided by the user; it contains a time period interval that is compared with the task date to check its validity.

It also contains a list of time series of power throughout the day, which are filtered by [reason code](https://eepublicdownloads.entsoe.eu/clean-documents/EDI/Library/Core/entso-e-code-list-v36r0.pdf): **A95** is excluded from the merging because it concerns the Frequency Containment Reserve (FCR), which is out of scope here.

Date validity is then checked against the time series periods, and the flow for this period is computed depending on the [specified curve type](https://eepublicdownloads.entsoe.eu/clean-documents/EDI/Library/cim_based/Introduction_of_different_Timeseries_possibilities__curvetypes__with_ENTSO-E_electronic_document_v1.4.pdf):

If the curve type is not **A01** or **A03**, an exception is thrown because it is not an acceptable input.
If it is one of these types, it defines how the time intervals are modeled:

**A01 :** $end(interval_i) = start(interval_i) + resolution$

**A03 :** $end(interval_i) = start(interval_{i+1})$
## German pre-merge
Since there are [several German TSOs](https://www.tsodsoplatform.eu/capacitypedia/germany), 5 different IGMs are received, with the "country" codes being D2, D4, D6, D7 and D8.

In this step, these are merged into a single German UCTE file, with the country code DE; this is the [German pre-merged IGM artifact](/doc/hourly_task/artifacts.md).
The XNodes merged during the process are then converted into German non-X nodes, since these are not representing a border node anymore.
A first load flow is then run on this merged German network.

Finally, the German internal mismatch $M$ is calculated by summing all internal net positions and distributing this mismatch on boundary lines proportionally:

$FLOW_{UPDATED} = FLOW_{INITIAL} + (M \times | \frac{FLOW_{INITIAL}}{\sum NP_{EXTERNAL}}|)$

## Denmark renaming
The IGM files received from the Danish TSO have nodes defined in the **##ZD1** zone and have names starting with D1. The converted network is saved as a [Denmark converted IGM artifact](/doc/hourly_task/artifacts.md).

To avoid clash with german country code, any node whose name starts with _D1_ will be moved in the **##ZDK** zone and renamed to start with _K1_.

An explicit list of specific nodes (HVDC ones) that do not start with _D1_ but are Danish nodes
will be moved in **##ZDK** zone and renamed to start with X. 

Any element (line, transformer...) that references these nodes is also renamed.
## HVDC alignment
### General principle
For each couple defined in the [HVDC alignment configuration](/doc/globalGridConfigurations.md#hvdc-alignment-configuration), a check is made for whether either node is missing from the virtual hub configuration.
If the two nodes have been recovered correctly, the corresponding countries are determined using the _RelatedMa_ field, followed by the corresponding IGMs.

If either node cannot be found, an error is emitted.
Then, if the boundary line associated with the reference or recessive node cannot be retrieved from the network, a warning is emitted.

If the two dangling lines have been recovered correctly, the HVDC alignment is applied:

- Boundary line and generator powers corresponding to the recessive X-Node are set to the opposite value of the reference one,
- The outage status of the recessive node is also aligned with the reference node.

### *alignStatus* option
In the HVDC alignment configuration, for each X-Nodes pair, there's an optional parameter called *alignStatus*. If it is set to *true* (at the time of writing, only Celtic X-Nodes are concerned), and one of the two X-Nodes is disconnected, then the other is too.

The modified IGMs are then saved in the artifacts with the same name.
## MONITA renaming
The nodes describing the MONITA (**MON**tenegro - **ITA**ly) HVDC don't start with an X. To include them correctly in the following calculations, they must be renamed:
- $ICEPR → XCEPR$
- $IKOTR → XKOTR$

