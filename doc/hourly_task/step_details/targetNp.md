# Target Net Positions calculation
The target net position $NP$ is calculated as follows:

$NP = NP_{BCIw/oHVDC} + outBciFlows$

with :
- $NP_{BCIw/oHVDC}$: The net position of the [BCI](/doc/hourly_task/step_details/bci.md) output without the HVDCs,
- $outBciFlows$: HVDC Flows + Flows out to areas not configured in the region [configuration](/doc/globalGridConfigurations.md) file.

There are a few special cases:
### Alegro & PiSa countries
To compensate for the fact that Alegro initial flows are already taken into account in the BCI target NP,
the gap between target and initial flow for $AL_{BE}$ for Belgium (respectively $AL_{DE}$ for Germany) is added to the previous formula:

Similarly, the target setpoints of PiSa nodes are removed from the French and Italian net positions (from the respective country, i.e. XFG.IL11 & XFG.IL13 for Italy, 12/14 for France as described [here](/doc/hourly_task/step_details/pisa.md))

### German virtual hubs
Some German virtual hubs have codes not beginning with X (**D2HWKR1D**, **D8BWW_25**...).
To keep coherence between the target net position and the net position computed with loadflow, the flow of these virtual hubs is subtracted from the target NP.

In the end, given:
- the Alegro mismatch $M_{AL}(country) =$ Alegro target flow – Alegro initial flow,
- the PiSa node setpoint $P(node)$
- $FLOW_{VHw/oX}$ the sum of flows over german VH not starting with X,

The resulting target net positions are:

$NP_{BE} = NP_{BCIw/oHVDC}(BE) + outBciFlows + M_{AL}(BE)$

$NP_{DE} = NP_{BCIw/oHVDC}(DE) + outBciFlows + M_{AL}(DE) - FLOW_{VHw/oX}$

$NP_{FR} = NP_{BCIw/oHVDC}(FR) + outBciFlows - P(XFG.IL12) - P(XFG.IL14)$

$NP_{IT} = NP_{BCIw/oHVDC}(IT) + outBciFlows - P(XFG.IL11) - P(XFG.IL13)$