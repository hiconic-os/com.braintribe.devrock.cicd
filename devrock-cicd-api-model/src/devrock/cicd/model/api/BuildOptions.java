// ============================================================================
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
// ============================================================================
package devrock.cicd.model.api;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import devrock.step.model.api.StepEndpointOptions;

@Alias("bo")
public interface BuildOptions extends StepEndpointOptions {

	EntityType<BuildOptions> T = EntityTypes.T(BuildOptions.class);

	/** Optional shared freshness identity for all commands of one pipeline run/attempt. */
	String getResolutionScope();
	void setResolutionScope(String value);

	String range = "range";
	
	@Alias("r")
	String getRange();
	void setRange(String range);
}
