# GLSK Quality check: detailled process
The computations described here are done on the input [GLSK](https://powsybl.readthedocs.io/projects/entsoe/en/latest/glsk/glsk.html). 
## Quality report generation
The generated quality report is an XML file that can contain warnings if:
- An explicitly named node cannot be found in the CGM,
- An explicitly named node is found, but no correct associated resource ([Generator](https://powsybl.readthedocs.io/projects/powsybl-core/en/stable/grid_model/network_subnetwork.html#generator) or [Load](https://powsybl.readthedocs.io/projects/powsybl-core/en/stable/grid_model/network_subnetwork.html#load)) can be found in the CGM,
- An explicitly named resource is found, but is not connected to the main synchronous component of the CGM.

## Actual GLSK generation
A new GLSK is then created, filtering blocks as follows:
- If the associated GLSK is a country GLSK block, no modification is done,
- If the associated GLSK is an auto GLSK block, invalid nodes are removed,
- If the associated GLSK is a manual GLSK block, invalid nodes are removed, and explicit factors are rescaled proportionally to their initial value to have a 100% factors sum.

If multiple blocks were used with a share value different of 100% (e.g., one GSK and one LSK), the share is never modified, except if one of the associated blocks is empty after previous filtering.
In that case, the other associated blocks share value is rescaled proportionally to their initial value to have a 100% share sum.

### Special case : Italian bidding zones
In the case of Italy, a GLSK with data for each [italian bidding zone](https://eepublicdownloads.entsoe.eu/clean-documents/cep/implementation/BZ/A4_BZRM_CSI_SQ.pdf) may be received. To use it for the following computations, it must be transformed into a single Italian block.

Depending on the inputs :
- If any bidding zone is defined with a *\<CountryGSK\>* block, an Italian block is created with a country block within.
- Otherwise, all Italian bidding zone nodes are gathered and grouped into a single Italian block with an *\<AutoNode\>* list. Any manual nodes are converted to auto nodes, with their factors removed.