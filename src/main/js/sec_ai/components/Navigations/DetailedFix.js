import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchIssues, fetchSourceCode, findProjects, getActiveproject, getAnalysisReport, getPullRequestDetails, getRuleDescriptor, sendToExternalApi } from '../APIs/api';
import IssueList from '../Description/IssueList';
import AiFix from '../Description/AiFix';
import DetailedDescription from '../Description/DetailedDescription';
import { selectAiSolution, selectIssues, selectSelectedIssue, selectSourceCode, setAiSolution, setIssues, setProjectKey, setSelectedIssue, setSourceCode } from '../../store/issuesReducer';


const _AINAVS = [ "Information", "AI Fix", "More Info"]

function DetailedFix({ jumpTarget, clearJumpTarget }) {

    // Redux hooks
    const dispatch = useDispatch();
    // Selectors to get issues and selected issue from the Redux store
    const issues = useSelector(selectIssues);
    const selectedIssue = useSelector(selectSelectedIssue);
    const sourceSnippet = useSelector(selectSourceCode);
    
    
    const [loading, setLoading] = useState(true);
    
    // const [apiResponse, setApiResponse] = useState(null);

    // Local state for the selected tab
    const [selectedTab, setSelectedTab] = useState("Information");

    // Local state for description, resources, and solution
    const [description, setDescription] = useState('');
    const [resources, setResources] = useState('');
    const [Information, setSolution] = useState('');


    const handleIssueClick = async (issue) => {
        dispatch(setAiSolution(null));
        dispatch(setSelectedIssue(issue));
        const snippet = await fetchSourceCode(issue.component, issue.line);
        dispatch(setSourceCode(snippet));
    };


    useEffect(() => {

        let isMounted = true;

        const fetchAll = async () => {
            const _projects = await findProjects();

            const queryParams = new URLSearchParams(window.location.search);
            const _id = queryParams.get("id");

            if (!_projects || !_id) return;

            const _activeProject = getActiveproject(_id, _projects);

            dispatch(setProjectKey(_activeProject.key))
            try {
                if (_activeProject && _activeProject.key) {
                    const _issues = await fetchIssues(_activeProject.key);
                    dispatch(setIssues(_issues));
                    setLoading(false);

                    if (jumpTarget) {
                        const match = _issues.find(i => i.key === jumpTarget.key);
                        if (match) {
                            dispatch(setSelectedIssue(match));
                            const snippet = await fetchSourceCode(match.component, match.line);
                            dispatch(setSourceCode(snippet));
                            clearJumpTarget(); // prevent infinite trigger
                        }
                    }
                } else {
                    console.warn("No active project found");
                    setLoading(false);
                }
            } catch (error) {
                console.error("Error fetching issues:", error);
                setLoading(false);
            }
        }

        fetchAll();

        return () => {
            isMounted = false; // cleanup on unmount
        };
    }, []);

    // Fetch the description and solution for the selected issue to display in the chat pane
    useEffect(() => {
        const fetchDescription = async () => {
            try {
                if (!selectedIssue || !selectedIssue.rule) {
                    console.warn('No rule selected');
                    return;
                }

                const response = await getRuleDescriptor(selectedIssue.rule);

                if (response && response.rules && response.rules.length > 0) {
                    console.log(response)
                    const sections = response.rules[0].descriptionSections || [];

                    const getSectionContent = (key) => {
                        const section = sections.find(sec => sec.key === key);
                        return section ? section.content : `${key} not available`;
                    };

                    // const descriptionContent = getSectionContent('introduction');
                    const solutionContent1 = getSectionContent('root_cause');
                    const solutionContent2 = getSectionContent('how_to_fix');

                    const solutionContent = `${solutionContent1}  ${solutionContent2}`;

                    const resources = getSectionContent('resources');

                    // setDescription(descriptionContent);
                    setSolution(solutionContent);
                    setResources(resources);
                } else {
                    console.warn('No description found for the selected rule');
                }
            } catch (error) {
                console.error('Error fetching description:', error);
            }
        };


        fetchDescription();
    }, [selectedIssue]);

    useEffect(() => {
        dispatch(setAiSolution(null));
    }, [selectedIssue]);



    return (
        <div style={styles.container}>
            <div style={styles.sidebar}>
                {loading ? (
                    <p style={styles.loadingText}>Loading issues...</p>
                ) : (
                    <ul style={styles.issueList}>
                        {issues.map(issue => (
                            <IssueList key={issue.key} issue={issue} handleIssueClick={handleIssueClick} />
                        ))}
                    </ul>
                )}
            </div>

            <div style={styles.chatPane}>
                {selectedIssue ? (
                    <div style={styles.detailWrapper}>
                        <h2 style={styles.mainTitle}>{selectedIssue.message}</h2>

                        <div style={styles.tabs}>
                            {_AINAVS.map(tab => (
                                <button
                                    key={tab}
                                    style={{
                                        ...styles.tab,
                                        ...(selectedTab === tab ? styles.activeTab : {})
                                    }}
                                    onClick={() => setSelectedTab(tab)}
                                >
                                    {tab}
                                </button>
                            ))}

                        </div>

                        <div style={styles.tabContent}>
                            {selectedTab === "AI Fix" && (
                                <AiFix sourceSnippet={sourceSnippet} />

                            )}
                            {/* {selectedTab === "Description" && (<DetailedDescription description={description} />)} */}
                            {selectedTab === "Information" && (<DetailedDescription description={Information} />)}
                            {selectedTab === "More Info" && (<DetailedDescription description={resources} />)}
                        </div>
                    </div>
                ) : (
                    <p style={styles.placeholderText}>Click an issue to view details and suggestions.</p>
                )}
            </div>
        </div>
    )
}

const styles = {
    container: { display: 'flex', height: 'inherit', fontFamily: 'Arial, sans-serif', flex: '1', width: '100%', maxWidth: '100%' },
    sidebar: {
        width: '22%',
        background: 'rgb(245, 247, 250)',
        borderRight: '1px solid rgb(221, 221, 221)',
        overflowY: 'auto',
        borderRadius: '20px',
        scrollbarWidth: 'none'
    },
    issueList: {
        listStyle: 'none',
        margin: 0,
        padding: '10px',
        display: 'flex',
        flexDirection: 'column',
        gap: '10px'
    },


    issueMessage: {
        fontWeight: 'bold',
        color: '#2b4c7e',
        fontSize: '13px'
    },
    issueSubtitle: {
        fontSize: '11px',
        color: '#555'
    },
    chatPane: { flex: 1, display: 'flex', flexDirection: 'column', padding: '10px', width: '100%', maxWidth: '100%', overflowY: 'auto', },
    chatWrapper: { display: 'flex', height: '100%', gap: '20px' },
    aiBox: { width: '50%', padding: '10px', backgroundColor: '#fff', borderRadius: '8px', border: '1px solid #ddd', overflowY: 'auto' },
    aiBoxLeft: { flex: 1, padding: '10px', backgroundColor: '#f8f8f8', borderRadius: '8px', border: '1px solid #ddd', overflowY: 'auto' },
    detailTitle: { fontSize: '16px', marginBottom: '10px' },
    loadingText: { fontStyle: 'italic', color: '#888' },
    placeholderText: { fontStyle: 'italic', color: '#aaa' },
    codeBlock: { backgroundColor: '#f6f8fa', fontFamily: 'monospace', fontSize: '13px', padding: '10px', borderRadius: '6px', marginTop: '10px' },
    highlightedLine: { backgroundColor: '#ffe9e9', fontWeight: 'bold' },
    fixButton: { marginTop: '10px', padding: '8px 12px', border: 'none', borderRadius: '5px', backgroundColor: '#4a90e2', color: 'white', cursor: 'pointer' },
    apiCard: { backgroundColor: '#e7f3ff', padding: '15px', borderRadius: '8px', border: '1px solid #b3d4fc' },
    apiTitle: { fontSize: '16px', fontWeight: 'bold', marginBottom: '10px' },
    detailWrapper: { padding: '20px' },
    mainTitle: {
        background: '#dde3ec',
        padding: '10px 15px',
        borderRadius: '10px',
        fontSize: '20px',
        color: '#2b4c7e',
        marginBottom: '20px'
    },
    tabs: {
        display: 'flex',
        gap: '10px',
        marginBottom: '20px'
    },
    tab: {
        padding: '10px 15px',
        borderRadius: '8px',
        border: 'none',
        background: '#d3d3d3',
        cursor: 'pointer',
        fontWeight: 'bold'
    },
    activeTab: {
        backgroundColor: '#fff',
        border: '2px solid #888'
    },
    tabContent: {
        background: '#fff',
        borderRadius: '10px',
        padding: '20px',
        boxShadow: '0 0 5px rgba(0,0,0,0.1)'
    },

};

export default DetailedFix